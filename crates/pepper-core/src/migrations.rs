use rusqlite::Connection;

use crate::error::PepperResult;

pub const LATEST_SCHEMA_VERSION: i64 = 1;

struct Migration {
    version: i64,
    sql: &'static str,
}

const MIGRATIONS: &[Migration] = &[Migration {
    version: 1,
    sql: r#"
CREATE TABLE IF NOT EXISTS varieties (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    species TEXT NOT NULL,
    origin TEXT NOT NULL DEFAULT '',
    heat_shu_min INTEGER,
    heat_shu_max INTEGER,
    days_to_maturity INTEGER,
    description TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS cross_events (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    code TEXT NOT NULL UNIQUE,
    seed_parent_variety_id INTEGER REFERENCES varieties(id) ON DELETE SET NULL,
    pollen_parent_variety_id INTEGER REFERENCES varieties(id) ON DELETE SET NULL,
    seed_parent_plant_id INTEGER,
    pollen_parent_plant_id INTEGER,
    target_generation TEXT NOT NULL,
    blossom_tag TEXT NOT NULL DEFAULT '',
    cross_date TEXT NOT NULL,
    pollination_method TEXT NOT NULL DEFAULT 'hand-pollinated',
    fruit_set INTEGER NOT NULL DEFAULT 0,
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS plants (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    variety_id INTEGER REFERENCES varieties(id) ON DELETE SET NULL,
    cross_event_id INTEGER REFERENCES cross_events(id) ON DELETE SET NULL,
    label TEXT NOT NULL,
    generation TEXT NOT NULL,
    pot_size TEXT NOT NULL,
    location_zone TEXT NOT NULL,
    qr_slug TEXT NOT NULL UNIQUE,
    planted_date TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'active',
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_plants_generation ON plants(generation);
CREATE INDEX IF NOT EXISTS idx_plants_zone ON plants(location_zone);
CREATE INDEX IF NOT EXISTS idx_plants_qr_slug ON plants(qr_slug);

CREATE TABLE IF NOT EXISTS pod_phenotypes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    plant_id INTEGER NOT NULL REFERENCES plants(id) ON DELETE CASCADE,
    recorded_date TEXT NOT NULL,
    photo_paths TEXT NOT NULL DEFAULT '[]',
    color_transitions TEXT NOT NULL DEFAULT '',
    shape TEXT NOT NULL DEFAULT '',
    length_mm REAL,
    width_mm REAL,
    wall_thickness TEXT NOT NULL DEFAULT '',
    heat_rating_1_10 INTEGER,
    flavor_notes TEXT NOT NULL DEFAULT '',
    aroma_notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_pod_phenotypes_plant ON pod_phenotypes(plant_id);

CREATE TABLE IF NOT EXISTS seed_lots (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    lot_code TEXT NOT NULL UNIQUE,
    variety_id INTEGER REFERENCES varieties(id) ON DELETE SET NULL,
    cross_event_id INTEGER REFERENCES cross_events(id) ON DELETE SET NULL,
    source_plant_id INTEGER REFERENCES plants(id) ON DELETE SET NULL,
    generation TEXT NOT NULL,
    harvest_date TEXT NOT NULL,
    isolation_method TEXT NOT NULL DEFAULT '',
    seed_count INTEGER NOT NULL DEFAULT 0,
    viability_pct REAL,
    storage_location TEXT NOT NULL DEFAULT '',
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS germination_batches (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    seed_lot_id INTEGER NOT NULL REFERENCES seed_lots(id) ON DELETE CASCADE,
    batch_code TEXT NOT NULL UNIQUE,
    method TEXT NOT NULL DEFAULT 'paper towel',
    started_date TEXT NOT NULL,
    seeds_sown INTEGER NOT NULL DEFAULT 0,
    seeds_sprouted INTEGER NOT NULL DEFAULT 0,
    first_sprout_date TEXT,
    temp_c REAL,
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_germination_seed_lot ON germination_batches(seed_lot_id);

CREATE TABLE IF NOT EXISTS care_and_environment_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    plant_id INTEGER REFERENCES plants(id) ON DELETE CASCADE,
    location_zone TEXT NOT NULL DEFAULT '',
    logged_at TEXT NOT NULL,
    log_type TEXT NOT NULL,
    temp_c REAL,
    humidity_pct REAL,
    ph REAL,
    ec_ms REAL,
    ppfd REAL,
    nutrient_mix TEXT NOT NULL DEFAULT '',
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_care_logs_plant ON care_and_environment_logs(plant_id);

CREATE TABLE IF NOT EXISTS harvest_and_sauce_batches (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    batch_code TEXT NOT NULL UNIQUE,
    harvest_date TEXT NOT NULL,
    batch_type TEXT NOT NULL,
    plant_id INTEGER REFERENCES plants(id) ON DELETE SET NULL,
    pod_count INTEGER NOT NULL DEFAULT 0,
    weight_grams REAL NOT NULL DEFAULT 0.0,
    ingredients TEXT NOT NULL DEFAULT '',
    fermentation_days INTEGER,
    final_ph REAL,
    bottles_yielded INTEGER,
    heat_rating_1_10 INTEGER,
    tasting_notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);
"#,
}];

pub fn run_migrations(conn: &Connection) -> PepperResult<i64> {
    conn.execute_batch(
        r#"
PRAGMA foreign_keys = ON;
CREATE TABLE IF NOT EXISTS schema_migrations (
    version INTEGER PRIMARY KEY,
    applied_at TEXT NOT NULL
);
"#,
    )?;

    let current: i64 = conn.query_row(
        "SELECT COALESCE(MAX(version), 0) FROM schema_migrations",
        [],
        |row| row.get(0),
    )?;

    let mut latest = current;
    for migration in MIGRATIONS {
        if migration.version > current {
            let tx = conn.unchecked_transaction()?;
            tx.execute_batch(migration.sql)?;
            tx.execute(
                "INSERT INTO schema_migrations (version, applied_at) VALUES (?1, ?2)",
                rusqlite::params![migration.version, chrono::Utc::now().to_rfc3339()],
            )?;
            tx.commit()?;
            latest = migration.version;
        }
    }

    Ok(latest)
}
