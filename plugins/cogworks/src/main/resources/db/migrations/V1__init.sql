CREATE TABLE IF NOT EXISTS schema_version (
    version INTEGER PRIMARY KEY,
    applied_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS machines (
    world_uuid TEXT NOT NULL,
    x INTEGER NOT NULL,
    y INTEGER NOT NULL,
    z INTEGER NOT NULL,
    chunk_x INTEGER NOT NULL,
    chunk_z INTEGER NOT NULL,
    type_id TEXT NOT NULL,
    axis TEXT NOT NULL,
    owner_uuid TEXT,
    company_id TEXT,
    configured_rpm_num INTEGER NOT NULL,
    configured_rpm_den INTEGER NOT NULL,
    redstone_powered INTEGER NOT NULL DEFAULT 0,
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (world_uuid, x, y, z)
);

CREATE INDEX IF NOT EXISTS idx_machines_chunk
    ON machines (world_uuid, chunk_x, chunk_z);

CREATE TABLE IF NOT EXISTS machine_inventories (
    world_uuid TEXT NOT NULL,
    x INTEGER NOT NULL,
    y INTEGER NOT NULL,
    z INTEGER NOT NULL,
    slot_index INTEGER NOT NULL,
    item_id TEXT NOT NULL,
    amount INTEGER NOT NULL,
    PRIMARY KEY (world_uuid, x, y, z, slot_index),
    FOREIGN KEY (world_uuid, x, y, z)
        REFERENCES machines (world_uuid, x, y, z)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    timestamp INTEGER NOT NULL,
    actor_uuid TEXT,
    action TEXT NOT NULL,
    target_pos TEXT,
    details TEXT
);
