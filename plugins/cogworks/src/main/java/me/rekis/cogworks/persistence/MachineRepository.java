package me.rekis.cogworks.persistence;

import me.rekis.cogworks.kinetic.BlockPos;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Storage DAO abstraction supporting SQLite (default) and future PostgreSQL/MariaDB backends.
 */
public interface MachineRepository extends AutoCloseable {

    void initialize();

    List<MachineRecord> findByChunk(UUID worldUuid, int chunkX, int chunkZ);

    List<MachineRecord> findByWorld(UUID worldUuid);

    void upsertBatch(Collection<MachineRecord> records);

    void delete(UUID worldUuid, BlockPos pos);

    List<MachineInventoryRecord> findInventoriesByChunk(UUID worldUuid, int chunkX, int chunkZ);

    void upsertInventorySlot(MachineInventoryRecord slot);

    void deleteInventorySlot(UUID worldUuid, BlockPos pos, int slotIndex);

    void recordAudit(UUID actorUuid, String action, String targetPos, String details);

    @Override
    void close();
}
