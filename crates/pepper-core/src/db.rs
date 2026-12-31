use std::path::Path;
use std::sync::Mutex;

use chrono::Utc;
use rusqlite::{params, Connection, OptionalExtension, Row};

use crate::error::{PepperError, PepperResult};
use crate::migrations::run_migrations;
use crate::models::*;

fn now_iso() -> String {
    Utc::now().to_rfc3339()
}

fn require_non_empty(value: &str, field: &str) -> PepperResult<()> {
    if value.trim().is_empty() {
        return Err(PepperError::Validation(format!("{field} cannot be empty")));
    }
    Ok(())
}

pub struct PepperDatabase {
    conn: Mutex<Connection>,
}

impl PepperDatabase {
    pub fn open<P: AsRef<Path>>(path: P) -> PepperResult<Self> {
        let conn = Connection::open(path)?;
        conn.execute_batch("PRAGMA journal_mode = WAL; PRAGMA foreign_keys = ON;")?;
        run_migrations(&conn)?;
        Ok(Self {
            conn: Mutex::new(conn),
        })
    }

    pub fn open_in_memory() -> PepperResult<Self> {
        let conn = Connection::open_in_memory()?;
        conn.execute_batch("PRAGMA foreign_keys = ON;")?;
        run_migrations(&conn)?;
        Ok(Self {
            conn: Mutex::new(conn),
        })
    }

    fn lock(&self) -> PepperResult<std::sync::MutexGuard<'_, Connection>> {
        self.conn
            .lock()
            .map_err(|_| PepperError::Database("database mutex poisoned".to_string()))
    }

    pub fn schema_version(&self) -> PepperResult<i64> {
        let conn = self.lock()?;
        let version: i64 = conn.query_row(
            "SELECT COALESCE(MAX(version), 0) FROM schema_migrations",
            [],
            |r| r.get(0),
        )?;
        Ok(version)
    }

    // ---- Varieties ----

    fn map_variety(row: &Row<'_>) -> rusqlite::Result<Variety> {
        Ok(Variety {
            id: row.get(0)?,
            name: row.get(1)?,
            species: row.get(2)?,
            origin: row.get(3)?,
            heat_shu_min: row.get(4)?,
            heat_shu_max: row.get(5)?,
            days_to_maturity: row.get(6)?,
            description: row.get(7)?,
            created_at: row.get(8)?,
        })
    }

    pub fn create_variety(&self, input: &NewVariety) -> PepperResult<Variety> {
        require_non_empty(&input.name, "variety name")?;
        require_non_empty(&input.species, "species")?;
        let conn = self.lock()?;
        let created_at = now_iso();
        conn.execute(
            "INSERT INTO varieties (name, species, origin, heat_shu_min, heat_shu_max, days_to_maturity, description, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)",
            params![
                input.name.trim(),
                input.species.trim(),
                input.origin,
                input.heat_shu_min,
                input.heat_shu_max,
                input.days_to_maturity,
                input.description,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(Variety {
            id,
            name: input.name.trim().to_string(),
            species: input.species.trim().to_string(),
            origin: input.origin.clone(),
            heat_shu_min: input.heat_shu_min,
            heat_shu_max: input.heat_shu_max,
            days_to_maturity: input.days_to_maturity,
            description: input.description.clone(),
            created_at,
        })
    }

    pub fn get_variety(&self, id: i64) -> PepperResult<Variety> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, name, species, origin, heat_shu_min, heat_shu_max, days_to_maturity, description, created_at
             FROM varieties WHERE id = ?1",
            params![id],
            Self::map_variety,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("variety {id}")))
    }

    pub fn list_varieties(&self) -> PepperResult<Vec<Variety>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, name, species, origin, heat_shu_min, heat_shu_max, days_to_maturity, description, created_at
             FROM varieties ORDER BY name ASC",
        )?;
        let rows = stmt
            .query_map([], Self::map_variety)?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_variety(&self, variety: &Variety) -> PepperResult<Variety> {
        require_non_empty(&variety.name, "variety name")?;
        let conn = self.lock()?;
        let affected = conn.execute(
            "UPDATE varieties
             SET name = ?1, species = ?2, origin = ?3, heat_shu_min = ?4, heat_shu_max = ?5,
                 days_to_maturity = ?6, description = ?7
             WHERE id = ?8",
            params![
                variety.name.trim(),
                variety.species.trim(),
                variety.origin,
                variety.heat_shu_min,
                variety.heat_shu_max,
                variety.days_to_maturity,
                variety.description,
                variety.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!("variety {}", variety.id)));
        }
        Ok(variety.clone())
    }

    pub fn delete_variety(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute("DELETE FROM varieties WHERE id = ?1", params![id])?;
        Ok(affected > 0)
    }

    // ---- Cross Events ----

    fn map_cross_event(row: &Row<'_>) -> rusqlite::Result<CrossEvent> {
        let fruit_set: i64 = row.get(10)?;
        Ok(CrossEvent {
            id: row.get(0)?,
            code: row.get(1)?,
            seed_parent_variety_id: row.get(2)?,
            pollen_parent_variety_id: row.get(3)?,
            seed_parent_plant_id: row.get(4)?,
            pollen_parent_plant_id: row.get(5)?,
            target_generation: row.get(6)?,
            blossom_tag: row.get(7)?,
            cross_date: row.get(8)?,
            pollination_method: row.get(9)?,
            fruit_set: fruit_set != 0,
            notes: row.get(11)?,
            created_at: row.get(12)?,
        })
    }

    pub fn create_cross_event(&self, input: &NewCrossEvent) -> PepperResult<CrossEvent> {
        require_non_empty(&input.code, "cross event code")?;
        require_non_empty(&input.target_generation, "target generation")?;
        let conn = self.lock()?;
        let created_at = now_iso();
        conn.execute(
            "INSERT INTO cross_events (code, seed_parent_variety_id, pollen_parent_variety_id,
                seed_parent_plant_id, pollen_parent_plant_id, target_generation, blossom_tag,
                cross_date, pollination_method, fruit_set, notes, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12)",
            params![
                input.code.trim(),
                input.seed_parent_variety_id,
                input.pollen_parent_variety_id,
                input.seed_parent_plant_id,
                input.pollen_parent_plant_id,
                input.target_generation.trim(),
                input.blossom_tag,
                input.cross_date,
                input.pollination_method,
                i64::from(input.fruit_set),
                input.notes,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(CrossEvent {
            id,
            code: input.code.trim().to_string(),
            seed_parent_variety_id: input.seed_parent_variety_id,
            pollen_parent_variety_id: input.pollen_parent_variety_id,
            seed_parent_plant_id: input.seed_parent_plant_id,
            pollen_parent_plant_id: input.pollen_parent_plant_id,
            target_generation: input.target_generation.trim().to_string(),
            blossom_tag: input.blossom_tag.clone(),
            cross_date: input.cross_date.clone(),
            pollination_method: input.pollination_method.clone(),
            fruit_set: input.fruit_set,
            notes: input.notes.clone(),
            created_at,
        })
    }

    pub fn get_cross_event(&self, id: i64) -> PepperResult<CrossEvent> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, code, seed_parent_variety_id, pollen_parent_variety_id,
                    seed_parent_plant_id, pollen_parent_plant_id, target_generation, blossom_tag,
                    cross_date, pollination_method, fruit_set, notes, created_at
             FROM cross_events WHERE id = ?1",
            params![id],
            Self::map_cross_event,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("cross_event {id}")))
    }

    pub fn list_cross_events(&self) -> PepperResult<Vec<CrossEvent>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, code, seed_parent_variety_id, pollen_parent_variety_id,
                    seed_parent_plant_id, pollen_parent_plant_id, target_generation, blossom_tag,
                    cross_date, pollination_method, fruit_set, notes, created_at
             FROM cross_events ORDER BY cross_date DESC, id DESC",
        )?;
        let rows = stmt
            .query_map([], Self::map_cross_event)?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_cross_event(&self, event: &CrossEvent) -> PepperResult<CrossEvent> {
        require_non_empty(&event.code, "cross event code")?;
        let conn = self.lock()?;
        let affected = conn.execute(
            "UPDATE cross_events
             SET code = ?1, seed_parent_variety_id = ?2, pollen_parent_variety_id = ?3,
                 seed_parent_plant_id = ?4, pollen_parent_plant_id = ?5, target_generation = ?6,
                 blossom_tag = ?7, cross_date = ?8, pollination_method = ?9, fruit_set = ?10, notes = ?11
             WHERE id = ?12",
            params![
                event.code.trim(),
                event.seed_parent_variety_id,
                event.pollen_parent_variety_id,
                event.seed_parent_plant_id,
                event.pollen_parent_plant_id,
                event.target_generation.trim(),
                event.blossom_tag,
                event.cross_date,
                event.pollination_method,
                i64::from(event.fruit_set),
                event.notes,
                event.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!("cross_event {}", event.id)));
        }
        Ok(event.clone())
    }

    pub fn delete_cross_event(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute("DELETE FROM cross_events WHERE id = ?1", params![id])?;
        Ok(affected > 0)
    }

    // ---- Plants ----

    fn map_plant(row: &Row<'_>) -> rusqlite::Result<Plant> {
        Ok(Plant {
            id: row.get(0)?,
            variety_id: row.get(1)?,
            cross_event_id: row.get(2)?,
            label: row.get(3)?,
            generation: row.get(4)?,
            pot_size: row.get(5)?,
            location_zone: row.get(6)?,
            qr_slug: row.get(7)?,
            planted_date: row.get(8)?,
            status: row.get(9)?,
            notes: row.get(10)?,
            created_at: row.get(11)?,
        })
    }

    pub fn create_plant(&self, input: &NewPlant) -> PepperResult<Plant> {
        require_non_empty(&input.label, "plant label")?;
        require_non_empty(&input.qr_slug, "qr slug")?;
        let conn = self.lock()?;
        let created_at = now_iso();
        conn.execute(
            "INSERT INTO plants (variety_id, cross_event_id, label, generation, pot_size,
                location_zone, qr_slug, planted_date, status, notes, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11)",
            params![
                input.variety_id,
                input.cross_event_id,
                input.label.trim(),
                input.generation.trim(),
                input.pot_size,
                input.location_zone,
                input.qr_slug.trim(),
                input.planted_date,
                input.status,
                input.notes,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(Plant {
            id,
            variety_id: input.variety_id,
            cross_event_id: input.cross_event_id,
            label: input.label.trim().to_string(),
            generation: input.generation.trim().to_string(),
            pot_size: input.pot_size.clone(),
            location_zone: input.location_zone.clone(),
            qr_slug: input.qr_slug.trim().to_string(),
            planted_date: input.planted_date.clone(),
            status: input.status.clone(),
            notes: input.notes.clone(),
            created_at,
        })
    }

    pub fn get_plant(&self, id: i64) -> PepperResult<Plant> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, variety_id, cross_event_id, label, generation, pot_size, location_zone,
                    qr_slug, planted_date, status, notes, created_at
             FROM plants WHERE id = ?1",
            params![id],
            Self::map_plant,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("plant {id}")))
    }

    pub fn get_plant_by_qr_slug(&self, qr_slug: &str) -> PepperResult<Option<Plant>> {
        let conn = self.lock()?;
        let plant = conn
            .query_row(
                "SELECT id, variety_id, cross_event_id, label, generation, pot_size, location_zone,
                        qr_slug, planted_date, status, notes, created_at
                 FROM plants WHERE qr_slug = ?1",
                params![qr_slug.trim()],
                Self::map_plant,
            )
            .optional()?;
        Ok(plant)
    }

    pub fn list_plants(
        &self,
        generation_filter: Option<&str>,
        zone_filter: Option<&str>,
        search_query: Option<&str>,
    ) -> PepperResult<Vec<Plant>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, variety_id, cross_event_id, label, generation, pot_size, location_zone,
                    qr_slug, planted_date, status, notes, created_at
             FROM plants
             WHERE (?1 IS NULL OR generation = ?1)
               AND (?2 IS NULL OR location_zone = ?2)
               AND (?3 IS NULL OR lower(label) LIKE '%' || lower(?3) || '%'
                    OR lower(qr_slug) LIKE '%' || lower(?3) || '%'
                    OR lower(location_zone) LIKE '%' || lower(?3) || '%')
             ORDER BY id DESC",
        )?;
        let rows = stmt
            .query_map(
                params![
                    generation_filter.filter(|s| !s.trim().is_empty()),
                    zone_filter.filter(|s| !s.trim().is_empty()),
                    search_query.filter(|s| !s.trim().is_empty()),
                ],
                Self::map_plant,
            )?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_plant(&self, plant: &Plant) -> PepperResult<Plant> {
        require_non_empty(&plant.label, "plant label")?;
        require_non_empty(&plant.qr_slug, "qr slug")?;
        let conn = self.lock()?;
        let affected = conn.execute(
            "UPDATE plants
             SET variety_id = ?1, cross_event_id = ?2, label = ?3, generation = ?4, pot_size = ?5,
                 location_zone = ?6, qr_slug = ?7, planted_date = ?8, status = ?9, notes = ?10
             WHERE id = ?11",
            params![
                plant.variety_id,
                plant.cross_event_id,
                plant.label.trim(),
                plant.generation.trim(),
                plant.pot_size,
                plant.location_zone,
                plant.qr_slug.trim(),
                plant.planted_date,
                plant.status,
                plant.notes,
                plant.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!("plant {}", plant.id)));
        }
        Ok(plant.clone())
    }

    pub fn delete_plant(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute("DELETE FROM plants WHERE id = ?1", params![id])?;
        Ok(affected > 0)
    }

    // ---- Pod Phenotypes ----

    fn map_pod_phenotype(row: &Row<'_>) -> rusqlite::Result<PodPhenotype> {
        let paths_json: String = row.get(3)?;
        let photo_paths: Vec<String> = serde_json::from_str(&paths_json).unwrap_or_default();
        Ok(PodPhenotype {
            id: row.get(0)?,
            plant_id: row.get(1)?,
            recorded_date: row.get(2)?,
            photo_paths,
            color_transitions: row.get(4)?,
            shape: row.get(5)?,
            length_mm: row.get(6)?,
            width_mm: row.get(7)?,
            wall_thickness: row.get(8)?,
            heat_rating_1_10: row.get(9)?,
            flavor_notes: row.get(10)?,
            aroma_notes: row.get(11)?,
            created_at: row.get(12)?,
        })
    }

    pub fn create_pod_phenotype(&self, input: &NewPodPhenotype) -> PepperResult<PodPhenotype> {
        let conn = self.lock()?;
        let created_at = now_iso();
        let photo_json = serde_json::to_string(&input.photo_paths)?;
        conn.execute(
            "INSERT INTO pod_phenotypes (plant_id, recorded_date, photo_paths, color_transitions,
                shape, length_mm, width_mm, wall_thickness, heat_rating_1_10, flavor_notes,
                aroma_notes, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12)",
            params![
                input.plant_id,
                input.recorded_date,
                photo_json,
                input.color_transitions,
                input.shape,
                input.length_mm,
                input.width_mm,
                input.wall_thickness,
                input.heat_rating_1_10,
                input.flavor_notes,
                input.aroma_notes,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(PodPhenotype {
            id,
            plant_id: input.plant_id,
            recorded_date: input.recorded_date.clone(),
            photo_paths: input.photo_paths.clone(),
            color_transitions: input.color_transitions.clone(),
            shape: input.shape.clone(),
            length_mm: input.length_mm,
            width_mm: input.width_mm,
            wall_thickness: input.wall_thickness.clone(),
            heat_rating_1_10: input.heat_rating_1_10,
            flavor_notes: input.flavor_notes.clone(),
            aroma_notes: input.aroma_notes.clone(),
            created_at,
        })
    }

    pub fn get_pod_phenotype(&self, id: i64) -> PepperResult<PodPhenotype> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, plant_id, recorded_date, photo_paths, color_transitions, shape,
                    length_mm, width_mm, wall_thickness, heat_rating_1_10, flavor_notes,
                    aroma_notes, created_at
             FROM pod_phenotypes WHERE id = ?1",
            params![id],
            Self::map_pod_phenotype,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("pod_phenotype {id}")))
    }

    pub fn list_pod_phenotypes(&self, plant_id: Option<i64>) -> PepperResult<Vec<PodPhenotype>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, plant_id, recorded_date, photo_paths, color_transitions, shape,
                    length_mm, width_mm, wall_thickness, heat_rating_1_10, flavor_notes,
                    aroma_notes, created_at
             FROM pod_phenotypes
             WHERE (?1 IS NULL OR plant_id = ?1)
             ORDER BY recorded_date DESC, id DESC",
        )?;
        let rows = stmt
            .query_map(params![plant_id], Self::map_pod_phenotype)?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_pod_phenotype(&self, item: &PodPhenotype) -> PepperResult<PodPhenotype> {
        let conn = self.lock()?;
        let photo_json = serde_json::to_string(&item.photo_paths)?;
        let affected = conn.execute(
            "UPDATE pod_phenotypes
             SET plant_id = ?1, recorded_date = ?2, photo_paths = ?3, color_transitions = ?4,
                 shape = ?5, length_mm = ?6, width_mm = ?7, wall_thickness = ?8,
                 heat_rating_1_10 = ?9, flavor_notes = ?10, aroma_notes = ?11
             WHERE id = ?12",
            params![
                item.plant_id,
                item.recorded_date,
                photo_json,
                item.color_transitions,
                item.shape,
                item.length_mm,
                item.width_mm,
                item.wall_thickness,
                item.heat_rating_1_10,
                item.flavor_notes,
                item.aroma_notes,
                item.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!("pod_phenotype {}", item.id)));
        }
        Ok(item.clone())
    }

    pub fn delete_pod_phenotype(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute("DELETE FROM pod_phenotypes WHERE id = ?1", params![id])?;
        Ok(affected > 0)
    }

    // ---- Seed Lots ----

    fn map_seed_lot(row: &Row<'_>) -> rusqlite::Result<SeedLot> {
        Ok(SeedLot {
            id: row.get(0)?,
            lot_code: row.get(1)?,
            variety_id: row.get(2)?,
            cross_event_id: row.get(3)?,
            source_plant_id: row.get(4)?,
            generation: row.get(5)?,
            harvest_date: row.get(6)?,
            isolation_method: row.get(7)?,
            seed_count: row.get(8)?,
            viability_pct: row.get(9)?,
            storage_location: row.get(10)?,
            notes: row.get(11)?,
            created_at: row.get(12)?,
        })
    }

    pub fn create_seed_lot(&self, input: &NewSeedLot) -> PepperResult<SeedLot> {
        require_non_empty(&input.lot_code, "seed lot code")?;
        let conn = self.lock()?;
        let created_at = now_iso();
        conn.execute(
            "INSERT INTO seed_lots (lot_code, variety_id, cross_event_id, source_plant_id,
                generation, harvest_date, isolation_method, seed_count, viability_pct,
                storage_location, notes, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12)",
            params![
                input.lot_code.trim(),
                input.variety_id,
                input.cross_event_id,
                input.source_plant_id,
                input.generation,
                input.harvest_date,
                input.isolation_method,
                input.seed_count,
                input.viability_pct,
                input.storage_location,
                input.notes,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(SeedLot {
            id,
            lot_code: input.lot_code.trim().to_string(),
            variety_id: input.variety_id,
            cross_event_id: input.cross_event_id,
            source_plant_id: input.source_plant_id,
            generation: input.generation.clone(),
            harvest_date: input.harvest_date.clone(),
            isolation_method: input.isolation_method.clone(),
            seed_count: input.seed_count,
            viability_pct: input.viability_pct,
            storage_location: input.storage_location.clone(),
            notes: input.notes.clone(),
            created_at,
        })
    }

    pub fn get_seed_lot(&self, id: i64) -> PepperResult<SeedLot> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, lot_code, variety_id, cross_event_id, source_plant_id, generation,
                    harvest_date, isolation_method, seed_count, viability_pct, storage_location,
                    notes, created_at
             FROM seed_lots WHERE id = ?1",
            params![id],
            Self::map_seed_lot,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("seed_lot {id}")))
    }

    pub fn list_seed_lots(&self) -> PepperResult<Vec<SeedLot>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, lot_code, variety_id, cross_event_id, source_plant_id, generation,
                    harvest_date, isolation_method, seed_count, viability_pct, storage_location,
                    notes, created_at
             FROM seed_lots ORDER BY harvest_date DESC, id DESC",
        )?;
        let rows = stmt
            .query_map([], Self::map_seed_lot)?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_seed_lot(&self, lot: &SeedLot) -> PepperResult<SeedLot> {
        require_non_empty(&lot.lot_code, "seed lot code")?;
        let conn = self.lock()?;
        let affected = conn.execute(
            "UPDATE seed_lots
             SET lot_code = ?1, variety_id = ?2, cross_event_id = ?3, source_plant_id = ?4,
                 generation = ?5, harvest_date = ?6, isolation_method = ?7, seed_count = ?8,
                 viability_pct = ?9, storage_location = ?10, notes = ?11
             WHERE id = ?12",
            params![
                lot.lot_code.trim(),
                lot.variety_id,
                lot.cross_event_id,
                lot.source_plant_id,
                lot.generation,
                lot.harvest_date,
                lot.isolation_method,
                lot.seed_count,
                lot.viability_pct,
                lot.storage_location,
                lot.notes,
                lot.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!("seed_lot {}", lot.id)));
        }
        Ok(lot.clone())
    }

    pub fn delete_seed_lot(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute("DELETE FROM seed_lots WHERE id = ?1", params![id])?;
        Ok(affected > 0)
    }

    // ---- Germination Batches ----

    fn map_germination_batch(row: &Row<'_>) -> rusqlite::Result<GerminationBatch> {
        Ok(GerminationBatch {
            id: row.get(0)?,
            seed_lot_id: row.get(1)?,
            batch_code: row.get(2)?,
            method: row.get(3)?,
            started_date: row.get(4)?,
            seeds_sown: row.get(5)?,
            seeds_sprouted: row.get(6)?,
            first_sprout_date: row.get(7)?,
            temp_c: row.get(8)?,
            notes: row.get(9)?,
            created_at: row.get(10)?,
        })
    }

    pub fn create_germination_batch(
        &self,
        input: &NewGerminationBatch,
    ) -> PepperResult<GerminationBatch> {
        require_non_empty(&input.batch_code, "germination batch code")?;
        let conn = self.lock()?;
        let created_at = now_iso();
        conn.execute(
            "INSERT INTO germination_batches (seed_lot_id, batch_code, method, started_date,
                seeds_sown, seeds_sprouted, first_sprout_date, temp_c, notes, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)",
            params![
                input.seed_lot_id,
                input.batch_code.trim(),
                input.method,
                input.started_date,
                input.seeds_sown,
                input.seeds_sprouted,
                input.first_sprout_date,
                input.temp_c,
                input.notes,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(GerminationBatch {
            id,
            seed_lot_id: input.seed_lot_id,
            batch_code: input.batch_code.trim().to_string(),
            method: input.method.clone(),
            started_date: input.started_date.clone(),
            seeds_sown: input.seeds_sown,
            seeds_sprouted: input.seeds_sprouted,
            first_sprout_date: input.first_sprout_date.clone(),
            temp_c: input.temp_c,
            notes: input.notes.clone(),
            created_at,
        })
    }

    pub fn get_germination_batch(&self, id: i64) -> PepperResult<GerminationBatch> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, seed_lot_id, batch_code, method, started_date, seeds_sown,
                    seeds_sprouted, first_sprout_date, temp_c, notes, created_at
             FROM germination_batches WHERE id = ?1",
            params![id],
            Self::map_germination_batch,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("germination_batch {id}")))
    }

    pub fn list_germination_batches(
        &self,
        seed_lot_id: Option<i64>,
    ) -> PepperResult<Vec<GerminationBatch>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, seed_lot_id, batch_code, method, started_date, seeds_sown,
                    seeds_sprouted, first_sprout_date, temp_c, notes, created_at
             FROM germination_batches
             WHERE (?1 IS NULL OR seed_lot_id = ?1)
             ORDER BY started_date DESC, id DESC",
        )?;
        let rows = stmt
            .query_map(params![seed_lot_id], Self::map_germination_batch)?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_germination_batch(
        &self,
        batch: &GerminationBatch,
    ) -> PepperResult<GerminationBatch> {
        require_non_empty(&batch.batch_code, "germination batch code")?;
        let conn = self.lock()?;
        let affected = conn.execute(
            "UPDATE germination_batches
             SET seed_lot_id = ?1, batch_code = ?2, method = ?3, started_date = ?4,
                 seeds_sown = ?5, seeds_sprouted = ?6, first_sprout_date = ?7, temp_c = ?8, notes = ?9
             WHERE id = ?10",
            params![
                batch.seed_lot_id,
                batch.batch_code.trim(),
                batch.method,
                batch.started_date,
                batch.seeds_sown,
                batch.seeds_sprouted,
                batch.first_sprout_date,
                batch.temp_c,
                batch.notes,
                batch.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!(
                "germination_batch {}",
                batch.id
            )));
        }
        Ok(batch.clone())
    }

    pub fn delete_germination_batch(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute("DELETE FROM germination_batches WHERE id = ?1", params![id])?;
        Ok(affected > 0)
    }

    // ---- Care & Environment Logs ----

    fn map_care_log(row: &Row<'_>) -> rusqlite::Result<CareAndEnvironmentLog> {
        Ok(CareAndEnvironmentLog {
            id: row.get(0)?,
            plant_id: row.get(1)?,
            location_zone: row.get(2)?,
            logged_at: row.get(3)?,
            log_type: row.get(4)?,
            temp_c: row.get(5)?,
            humidity_pct: row.get(6)?,
            ph: row.get(7)?,
            ec_ms: row.get(8)?,
            ppfd: row.get(9)?,
            nutrient_mix: row.get(10)?,
            notes: row.get(11)?,
            created_at: row.get(12)?,
        })
    }

    pub fn create_care_log(
        &self,
        input: &NewCareAndEnvironmentLog,
    ) -> PepperResult<CareAndEnvironmentLog> {
        require_non_empty(&input.log_type, "log type")?;
        let conn = self.lock()?;
        let created_at = now_iso();
        conn.execute(
            "INSERT INTO care_and_environment_logs (plant_id, location_zone, logged_at, log_type,
                temp_c, humidity_pct, ph, ec_ms, ppfd, nutrient_mix, notes, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12)",
            params![
                input.plant_id,
                input.location_zone,
                input.logged_at,
                input.log_type,
                input.temp_c,
                input.humidity_pct,
                input.ph,
                input.ec_ms,
                input.ppfd,
                input.nutrient_mix,
                input.notes,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(CareAndEnvironmentLog {
            id,
            plant_id: input.plant_id,
            location_zone: input.location_zone.clone(),
            logged_at: input.logged_at.clone(),
            log_type: input.log_type.clone(),
            temp_c: input.temp_c,
            humidity_pct: input.humidity_pct,
            ph: input.ph,
            ec_ms: input.ec_ms,
            ppfd: input.ppfd,
            nutrient_mix: input.nutrient_mix.clone(),
            notes: input.notes.clone(),
            created_at,
        })
    }

    pub fn get_care_log(&self, id: i64) -> PepperResult<CareAndEnvironmentLog> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, plant_id, location_zone, logged_at, log_type, temp_c, humidity_pct,
                    ph, ec_ms, ppfd, nutrient_mix, notes, created_at
             FROM care_and_environment_logs WHERE id = ?1",
            params![id],
            Self::map_care_log,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("care_log {id}")))
    }

    pub fn list_care_logs(&self, plant_id: Option<i64>) -> PepperResult<Vec<CareAndEnvironmentLog>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, plant_id, location_zone, logged_at, log_type, temp_c, humidity_pct,
                    ph, ec_ms, ppfd, nutrient_mix, notes, created_at
             FROM care_and_environment_logs
             WHERE (?1 IS NULL OR plant_id = ?1)
             ORDER BY logged_at DESC, id DESC",
        )?;
        let rows = stmt
            .query_map(params![plant_id], Self::map_care_log)?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_care_log(
        &self,
        log: &CareAndEnvironmentLog,
    ) -> PepperResult<CareAndEnvironmentLog> {
        let conn = self.lock()?;
        let affected = conn.execute(
            "UPDATE care_and_environment_logs
             SET plant_id = ?1, location_zone = ?2, logged_at = ?3, log_type = ?4, temp_c = ?5,
                 humidity_pct = ?6, ph = ?7, ec_ms = ?8, ppfd = ?9, nutrient_mix = ?10, notes = ?11
             WHERE id = ?12",
            params![
                log.plant_id,
                log.location_zone,
                log.logged_at,
                log.log_type,
                log.temp_c,
                log.humidity_pct,
                log.ph,
                log.ec_ms,
                log.ppfd,
                log.nutrient_mix,
                log.notes,
                log.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!("care_log {}", log.id)));
        }
        Ok(log.clone())
    }

    pub fn delete_care_log(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute(
            "DELETE FROM care_and_environment_logs WHERE id = ?1",
            params![id],
        )?;
        Ok(affected > 0)
    }

    // ---- Harvest & Sauce Batches ----

    fn map_harvest_batch(row: &Row<'_>) -> rusqlite::Result<HarvestAndSauceBatch> {
        Ok(HarvestAndSauceBatch {
            id: row.get(0)?,
            batch_code: row.get(1)?,
            harvest_date: row.get(2)?,
            batch_type: row.get(3)?,
            plant_id: row.get(4)?,
            pod_count: row.get(5)?,
            weight_grams: row.get(6)?,
            ingredients: row.get(7)?,
            fermentation_days: row.get(8)?,
            final_ph: row.get(9)?,
            bottles_yielded: row.get(10)?,
            heat_rating_1_10: row.get(11)?,
            tasting_notes: row.get(12)?,
            created_at: row.get(13)?,
        })
    }

    pub fn create_harvest_batch(
        &self,
        input: &NewHarvestAndSauceBatch,
    ) -> PepperResult<HarvestAndSauceBatch> {
        require_non_empty(&input.batch_code, "harvest batch code")?;
        let conn = self.lock()?;
        let created_at = now_iso();
        conn.execute(
            "INSERT INTO harvest_and_sauce_batches (batch_code, harvest_date, batch_type, plant_id,
                pod_count, weight_grams, ingredients, fermentation_days, final_ph, bottles_yielded,
                heat_rating_1_10, tasting_notes, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13)",
            params![
                input.batch_code.trim(),
                input.harvest_date,
                input.batch_type,
                input.plant_id,
                input.pod_count,
                input.weight_grams,
                input.ingredients,
                input.fermentation_days,
                input.final_ph,
                input.bottles_yielded,
                input.heat_rating_1_10,
                input.tasting_notes,
                created_at
            ],
        )?;
        let id = conn.last_insert_rowid();
        Ok(HarvestAndSauceBatch {
            id,
            batch_code: input.batch_code.trim().to_string(),
            harvest_date: input.harvest_date.clone(),
            batch_type: input.batch_type.clone(),
            plant_id: input.plant_id,
            pod_count: input.pod_count,
            weight_grams: input.weight_grams,
            ingredients: input.ingredients.clone(),
            fermentation_days: input.fermentation_days,
            final_ph: input.final_ph,
            bottles_yielded: input.bottles_yielded,
            heat_rating_1_10: input.heat_rating_1_10,
            tasting_notes: input.tasting_notes.clone(),
            created_at,
        })
    }

    pub fn get_harvest_batch(&self, id: i64) -> PepperResult<HarvestAndSauceBatch> {
        let conn = self.lock()?;
        conn.query_row(
            "SELECT id, batch_code, harvest_date, batch_type, plant_id, pod_count, weight_grams,
                    ingredients, fermentation_days, final_ph, bottles_yielded, heat_rating_1_10,
                    tasting_notes, created_at
             FROM harvest_and_sauce_batches WHERE id = ?1",
            params![id],
            Self::map_harvest_batch,
        )
        .optional()?
        .ok_or_else(|| PepperError::NotFound(format!("harvest_batch {id}")))
    }

    pub fn list_harvest_batches(
        &self,
        plant_id: Option<i64>,
    ) -> PepperResult<Vec<HarvestAndSauceBatch>> {
        let conn = self.lock()?;
        let mut stmt = conn.prepare(
            "SELECT id, batch_code, harvest_date, batch_type, plant_id, pod_count, weight_grams,
                    ingredients, fermentation_days, final_ph, bottles_yielded, heat_rating_1_10,
                    tasting_notes, created_at
             FROM harvest_and_sauce_batches
             WHERE (?1 IS NULL OR plant_id = ?1)
             ORDER BY harvest_date DESC, id DESC",
        )?;
        let rows = stmt
            .query_map(params![plant_id], Self::map_harvest_batch)?
            .collect::<Result<Vec<_>, _>>()?;
        Ok(rows)
    }

    pub fn update_harvest_batch(
        &self,
        batch: &HarvestAndSauceBatch,
    ) -> PepperResult<HarvestAndSauceBatch> {
        require_non_empty(&batch.batch_code, "harvest batch code")?;
        let conn = self.lock()?;
        let affected = conn.execute(
            "UPDATE harvest_and_sauce_batches
             SET batch_code = ?1, harvest_date = ?2, batch_type = ?3, plant_id = ?4,
                 pod_count = ?5, weight_grams = ?6, ingredients = ?7, fermentation_days = ?8,
                 final_ph = ?9, bottles_yielded = ?10, heat_rating_1_10 = ?11, tasting_notes = ?12
             WHERE id = ?13",
            params![
                batch.batch_code.trim(),
                batch.harvest_date,
                batch.batch_type,
                batch.plant_id,
                batch.pod_count,
                batch.weight_grams,
                batch.ingredients,
                batch.fermentation_days,
                batch.final_ph,
                batch.bottles_yielded,
                batch.heat_rating_1_10,
                batch.tasting_notes,
                batch.id
            ],
        )?;
        if affected == 0 {
            return Err(PepperError::NotFound(format!("harvest_batch {}", batch.id)));
        }
        Ok(batch.clone())
    }

    pub fn delete_harvest_batch(&self, id: i64) -> PepperResult<bool> {
        let conn = self.lock()?;
        let affected = conn.execute(
            "DELETE FROM harvest_and_sauce_batches WHERE id = ?1",
            params![id],
        )?;
        Ok(affected > 0)
    }
}
