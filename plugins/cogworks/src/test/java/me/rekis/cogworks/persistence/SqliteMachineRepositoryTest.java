package me.rekis.cogworks.persistence;

import me.rekis.cogworks.kinetic.Axis3D;
import me.rekis.cogworks.kinetic.BlockPos;
import me.rekis.cogworks.kinetic.KineticBlockType;
import me.rekis.cogworks.kinetic.Rational;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SqliteMachineRepositoryTest {

    @Test
    void persistsMachinesInventoriesOwnershipAndCascadeDeletes(@TempDir Path tempDir) {
        File dbFile = tempDir.resolve("gearhaven-test.db").toFile();
        UUID worldId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        BlockPos depotPos = new BlockPos(18, 64, -5); // chunk (1, -1)
        BlockPos pressPos = new BlockPos(18, 66, -5);

        try (SqliteMachineRepository repo = new SqliteMachineRepository(dbFile)) {
            repo.initialize();

            repo.upsertBatch(List.of(
                    new MachineRecord(worldId, depotPos, KineticBlockType.DEPOT, Axis3D.Y, ownerId, null, Rational.ZERO, false),
                    new MachineRecord(worldId, pressPos, KineticBlockType.MECHANICAL_PRESS, Axis3D.X, ownerId, "ironvale", Rational.of(32), false)
            ));
            repo.upsertInventorySlot(new MachineInventoryRecord(worldId, depotPos, 0, "minecraft:iron_ingot", 16));
            repo.recordAudit(ownerId, "PLACE", depotPos.toKey(), "depot");

            // Query by chunk
            List<MachineRecord> chunkMachines = repo.findByChunk(worldId, depotPos.chunkX(), depotPos.chunkZ());
            assertEquals(2, chunkMachines.size());
            assertEquals(ownerId, chunkMachines.get(0).ownerUuid());

            List<MachineInventoryRecord> chunkInvs = repo.findInventoriesByChunk(worldId, depotPos.chunkX(), depotPos.chunkZ());
            assertEquals(1, chunkInvs.size());
            assertEquals("minecraft:iron_ingot", chunkInvs.get(0).itemId());
            assertEquals(16, chunkInvs.get(0).amount());

            // Delete depot -> inventory cascades cleanly
            repo.delete(worldId, depotPos);
            assertEquals(1, repo.findByChunk(worldId, depotPos.chunkX(), depotPos.chunkZ()).size());
            assertTrue(repo.findInventoriesByChunk(worldId, depotPos.chunkX(), depotPos.chunkZ()).isEmpty());
        }
    }
}
