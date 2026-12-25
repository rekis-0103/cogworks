package me.rekis.cogworks.persistence;

import me.rekis.cogworks.kinetic.Axis3D;
import me.rekis.cogworks.kinetic.BlockPos;
import me.rekis.cogworks.kinetic.KineticBlockType;
import me.rekis.cogworks.kinetic.Rational;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * SQLite WAL-mode repository with atomic transactions and chunk-indexed reads.
 */
public final class SqliteMachineRepository implements MachineRepository {

    private final File dbFile;
    private Connection connection;

    public SqliteMachineRepository(File dbFile) {
        this.dbFile = dbFile;
    }

    @Override
    public synchronized void initialize() {
        try {
            File parent = dbFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL;");
                st.execute("PRAGMA synchronous=NORMAL;");
                st.execute("PRAGMA foreign_keys=ON;");
            }
            applyMigrationV1();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize SQLite database at " + dbFile, e);
        }
    }

    private void applyMigrationV1() throws IOException, SQLException {
        String sql;
        try (InputStream in = getClass().getResourceAsStream("/db/migrations/V1__init.sql")) {
            if (in == null) {
                throw new IOException("Missing migration resource /db/migrations/V1__init.sql");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                sql = reader.lines().collect(Collectors.joining("\n"));
            }
        }

        connection.setAutoCommit(false);
        try (Statement st = connection.createStatement()) {
            for (String raw : sql.split(";")) {
                String trimmed = raw.trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR IGNORE INTO schema_version (version, applied_at) VALUES (1, ?)")) {
                ps.setLong(1, System.currentTimeMillis());
                ps.executeUpdate();
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    @Override
    public synchronized List<MachineRecord> findByChunk(UUID worldUuid, int chunkX, int chunkZ) {
        String sql = "SELECT x, y, z, type_id, axis, owner_uuid, company_id, configured_rpm_num, configured_rpm_den, redstone_powered "
                + "FROM machines WHERE world_uuid = ? AND chunk_x = ? AND chunk_z = ?";
        List<MachineRecord> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, worldUuid.toString());
            ps.setInt(2, chunkX);
            ps.setInt(3, chunkZ);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MachineRecord rec = mapMachineRow(worldUuid, rs);
                    if (rec != null) result.add(rec);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load machines for chunk (" + chunkX + "," + chunkZ + ")", e);
        }
        return result;
    }

    @Override
    public synchronized List<MachineRecord> findByWorld(UUID worldUuid) {
        String sql = "SELECT x, y, z, type_id, axis, owner_uuid, company_id, configured_rpm_num, configured_rpm_den, redstone_powered "
                + "FROM machines WHERE world_uuid = ?";
        List<MachineRecord> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, worldUuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MachineRecord rec = mapMachineRow(worldUuid, rs);
                    if (rec != null) result.add(rec);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load machines for world " + worldUuid, e);
        }
        return result;
    }

    private static MachineRecord mapMachineRow(UUID worldUuid, ResultSet rs) throws SQLException {
        KineticBlockType type = KineticBlockType.fromId(rs.getString("type_id"));
        if (type == null) return null;
        Axis3D axis = Axis3D.valueOf(rs.getString("axis"));
        String ownerStr = rs.getString("owner_uuid");
        UUID ownerUuid = (ownerStr != null && !ownerStr.isEmpty()) ? UUID.fromString(ownerStr) : null;
        String companyId = rs.getString("company_id");
        Rational rpm = Rational.of(rs.getLong("configured_rpm_num"), rs.getLong("configured_rpm_den"));
        boolean powered = rs.getInt("redstone_powered") != 0;
        BlockPos pos = new BlockPos(rs.getInt("x"), rs.getInt("y"), rs.getInt("z"));
        return new MachineRecord(worldUuid, pos, type, axis, ownerUuid, companyId, rpm, powered);
    }

    @Override
    public synchronized void upsertBatch(Collection<MachineRecord> records) {
        if (records.isEmpty()) return;
        String sql = "INSERT INTO machines (world_uuid, x, y, z, chunk_x, chunk_z, type_id, axis, owner_uuid, company_id, "
                + "configured_rpm_num, configured_rpm_den, redstone_powered, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(world_uuid, x, y, z) DO UPDATE SET "
                + "type_id=excluded.type_id, axis=excluded.axis, owner_uuid=excluded.owner_uuid, "
                + "company_id=excluded.company_id, configured_rpm_num=excluded.configured_rpm_num, "
                + "configured_rpm_den=excluded.configured_rpm_den, redstone_powered=excluded.redstone_powered, "
                + "updated_at=excluded.updated_at";
        long now = System.currentTimeMillis();
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                for (MachineRecord r : records) {
                    ps.setString(1, r.worldUuid().toString());
                    ps.setInt(2, r.pos().x());
                    ps.setInt(3, r.pos().y());
                    ps.setInt(4, r.pos().z());
                    ps.setInt(5, r.pos().chunkX());
                    ps.setInt(6, r.pos().chunkZ());
                    ps.setString(7, r.type().id());
                    ps.setString(8, r.axis().name());
                    ps.setString(9, r.ownerUuid() != null ? r.ownerUuid().toString() : null);
                    ps.setString(10, r.companyId());
                    ps.setLong(11, r.configuredRpm().numerator());
                    ps.setLong(12, r.configuredRpm().denominator());
                    ps.setInt(13, r.redstonePowered() ? 1 : 0);
                    ps.setLong(14, now);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to batch upsert machines", e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ignored) {}
        }
    }

    @Override
    public synchronized void delete(UUID worldUuid, BlockPos pos) {
        String sql = "DELETE FROM machines WHERE world_uuid = ? AND x = ? AND y = ? AND z = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, worldUuid.toString());
            ps.setInt(2, pos.x());
            ps.setInt(3, pos.y());
            ps.setInt(4, pos.z());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete machine at " + pos.toKey(), e);
        }
    }

    @Override
    public synchronized List<MachineInventoryRecord> findInventoriesByChunk(UUID worldUuid, int chunkX, int chunkZ) {
        String sql = "SELECT i.x, i.y, i.z, i.slot_index, i.item_id, i.amount "
                + "FROM machine_inventories i "
                + "JOIN machines m ON m.world_uuid = i.world_uuid AND m.x = i.x AND m.y = i.y AND m.z = i.z "
                + "WHERE m.world_uuid = ? AND m.chunk_x = ? AND m.chunk_z = ?";
        List<MachineInventoryRecord> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, worldUuid.toString());
            ps.setInt(2, chunkX);
            ps.setInt(3, chunkZ);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new MachineInventoryRecord(
                            worldUuid,
                            new BlockPos(rs.getInt("x"), rs.getInt("y"), rs.getInt("z")),
                            rs.getInt("slot_index"),
                            rs.getString("item_id"),
                            rs.getInt("amount")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load inventories for chunk (" + chunkX + "," + chunkZ + ")", e);
        }
        return result;
    }

    @Override
    public synchronized void upsertInventorySlot(MachineInventoryRecord slot) {
        String sql = "INSERT INTO machine_inventories (world_uuid, x, y, z, slot_index, item_id, amount) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(world_uuid, x, y, z, slot_index) DO UPDATE SET "
                + "item_id=excluded.item_id, amount=excluded.amount";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, slot.worldUuid().toString());
            ps.setInt(2, slot.pos().x());
            ps.setInt(3, slot.pos().y());
            ps.setInt(4, slot.pos().z());
            ps.setInt(5, slot.slotIndex());
            ps.setString(6, slot.itemId());
            ps.setInt(7, slot.amount());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to upsert machine inventory slot", e);
        }
    }

    @Override
    public synchronized void deleteInventorySlot(UUID worldUuid, BlockPos pos, int slotIndex) {
        String sql = "DELETE FROM machine_inventories WHERE world_uuid = ? AND x = ? AND y = ? AND z = ? AND slot_index = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, worldUuid.toString());
            ps.setInt(2, pos.x());
            ps.setInt(3, pos.y());
            ps.setInt(4, pos.z());
            ps.setInt(5, slotIndex);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete machine inventory slot", e);
        }
    }

    @Override
    public synchronized void recordAudit(UUID actorUuid, String action, String targetPos, String details) {
        String sql = "INSERT INTO audit_logs (timestamp, actor_uuid, action, target_pos, details) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, System.currentTimeMillis());
            ps.setString(2, actorUuid != null ? actorUuid.toString() : null);
            ps.setString(3, action);
            ps.setString(4, targetPos);
            ps.setString(5, details);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to write audit log", e);
        }
    }

    @Override
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {}
            connection = null;
        }
    }
}
