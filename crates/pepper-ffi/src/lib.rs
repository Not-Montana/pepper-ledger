use std::sync::Arc;

use pepper_core as core;

uniffi::setup_scaffolding!();

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum FfiError {
    #[error("database error: {message}")]
    Database { message: String },
    #[error("not found: {message}")]
    NotFound { message: String },
    #[error("validation error: {message}")]
    Validation { message: String },
    #[error("serialization error: {message}")]
    Serialization { message: String },
    #[error("pdf generation error: {message}")]
    PdfGeneration { message: String },
    #[error("io error: {message}")]
    Io { message: String },
}

impl From<core::PepperError> for FfiError {
    fn from(err: core::PepperError) -> Self {
        match err {
            core::PepperError::Database(message) => FfiError::Database { message },
            core::PepperError::NotFound(message) => FfiError::NotFound { message },
            core::PepperError::Validation(message) => FfiError::Validation { message },
            core::PepperError::Serialization(message) => FfiError::Serialization { message },
            core::PepperError::PdfGeneration(message) => FfiError::PdfGeneration { message },
            core::PepperError::Io(message) => FfiError::Io { message },
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct Variety {
    pub id: i64,
    pub name: String,
    pub species: String,
    pub origin: String,
    pub heat_shu_min: Option<i64>,
    pub heat_shu_max: Option<i64>,
    pub days_to_maturity: Option<i64>,
    pub description: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewVariety {
    pub name: String,
    pub species: String,
    pub origin: String,
    pub heat_shu_min: Option<i64>,
    pub heat_shu_max: Option<i64>,
    pub days_to_maturity: Option<i64>,
    pub description: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct CrossEvent {
    pub id: i64,
    pub code: String,
    pub seed_parent_variety_id: Option<i64>,
    pub pollen_parent_variety_id: Option<i64>,
    pub seed_parent_plant_id: Option<i64>,
    pub pollen_parent_plant_id: Option<i64>,
    pub target_generation: String,
    pub blossom_tag: String,
    pub cross_date: String,
    pub pollination_method: String,
    pub fruit_set: bool,
    pub notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewCrossEvent {
    pub code: String,
    pub seed_parent_variety_id: Option<i64>,
    pub pollen_parent_variety_id: Option<i64>,
    pub seed_parent_plant_id: Option<i64>,
    pub pollen_parent_plant_id: Option<i64>,
    pub target_generation: String,
    pub blossom_tag: String,
    pub cross_date: String,
    pub pollination_method: String,
    pub fruit_set: bool,
    pub notes: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct Plant {
    pub id: i64,
    pub variety_id: Option<i64>,
    pub cross_event_id: Option<i64>,
    pub label: String,
    pub generation: String,
    pub pot_size: String,
    pub location_zone: String,
    pub qr_slug: String,
    pub planted_date: String,
    pub status: String,
    pub notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewPlant {
    pub variety_id: Option<i64>,
    pub cross_event_id: Option<i64>,
    pub label: String,
    pub generation: String,
    pub pot_size: String,
    pub location_zone: String,
    pub qr_slug: String,
    pub planted_date: String,
    pub status: String,
    pub notes: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct PodPhenotype {
    pub id: i64,
    pub plant_id: i64,
    pub recorded_date: String,
    pub photo_paths: Vec<String>,
    pub color_transitions: String,
    pub shape: String,
    pub length_mm: Option<f64>,
    pub width_mm: Option<f64>,
    pub wall_thickness: String,
    pub heat_rating_1_10: Option<i64>,
    pub flavor_notes: String,
    pub aroma_notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewPodPhenotype {
    pub plant_id: i64,
    pub recorded_date: String,
    pub photo_paths: Vec<String>,
    pub color_transitions: String,
    pub shape: String,
    pub length_mm: Option<f64>,
    pub width_mm: Option<f64>,
    pub wall_thickness: String,
    pub heat_rating_1_10: Option<i64>,
    pub flavor_notes: String,
    pub aroma_notes: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SeedLot {
    pub id: i64,
    pub lot_code: String,
    pub variety_id: Option<i64>,
    pub cross_event_id: Option<i64>,
    pub source_plant_id: Option<i64>,
    pub generation: String,
    pub harvest_date: String,
    pub isolation_method: String,
    pub seed_count: i64,
    pub viability_pct: Option<f64>,
    pub storage_location: String,
    pub notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewSeedLot {
    pub lot_code: String,
    pub variety_id: Option<i64>,
    pub cross_event_id: Option<i64>,
    pub source_plant_id: Option<i64>,
    pub generation: String,
    pub harvest_date: String,
    pub isolation_method: String,
    pub seed_count: i64,
    pub viability_pct: Option<f64>,
    pub storage_location: String,
    pub notes: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct GerminationBatch {
    pub id: i64,
    pub seed_lot_id: i64,
    pub batch_code: String,
    pub method: String,
    pub started_date: String,
    pub seeds_sown: i64,
    pub seeds_sprouted: i64,
    pub first_sprout_date: Option<String>,
    pub temp_c: Option<f64>,
    pub notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewGerminationBatch {
    pub seed_lot_id: i64,
    pub batch_code: String,
    pub method: String,
    pub started_date: String,
    pub seeds_sown: i64,
    pub seeds_sprouted: i64,
    pub first_sprout_date: Option<String>,
    pub temp_c: Option<f64>,
    pub notes: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct CareAndEnvironmentLog {
    pub id: i64,
    pub plant_id: Option<i64>,
    pub location_zone: String,
    pub logged_at: String,
    pub log_type: String,
    pub temp_c: Option<f64>,
    pub humidity_pct: Option<f64>,
    pub ph: Option<f64>,
    pub ec_ms: Option<f64>,
    pub ppfd: Option<f64>,
    pub nutrient_mix: String,
    pub notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewCareAndEnvironmentLog {
    pub plant_id: Option<i64>,
    pub location_zone: String,
    pub logged_at: String,
    pub log_type: String,
    pub temp_c: Option<f64>,
    pub humidity_pct: Option<f64>,
    pub ph: Option<f64>,
    pub ec_ms: Option<f64>,
    pub ppfd: Option<f64>,
    pub nutrient_mix: String,
    pub notes: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct HarvestAndSauceBatch {
    pub id: i64,
    pub batch_code: String,
    pub harvest_date: String,
    pub batch_type: String,
    pub plant_id: Option<i64>,
    pub pod_count: i64,
    pub weight_grams: f64,
    pub ingredients: String,
    pub fermentation_days: Option<i64>,
    pub final_ph: Option<f64>,
    pub bottles_yielded: Option<i64>,
    pub heat_rating_1_10: Option<i64>,
    pub tasting_notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct NewHarvestAndSauceBatch {
    pub batch_code: String,
    pub harvest_date: String,
    pub batch_type: String,
    pub plant_id: Option<i64>,
    pub pod_count: i64,
    pub weight_grams: f64,
    pub ingredients: String,
    pub fermentation_days: Option<i64>,
    pub final_ph: Option<f64>,
    pub bottles_yielded: Option<i64>,
    pub heat_rating_1_10: Option<i64>,
    pub tasting_notes: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct QrLabelItem {
    pub title: String,
    pub subtitle: String,
    pub generation: String,
    pub zone: String,
    pub qr_slug: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct LedgerBackup {
    pub schema_version: i64,
    pub exported_at: String,
    pub varieties: Vec<Variety>,
    pub cross_events: Vec<CrossEvent>,
    pub plants: Vec<Plant>,
    pub pod_phenotypes: Vec<PodPhenotype>,
    pub seed_lots: Vec<SeedLot>,
    pub germination_batches: Vec<GerminationBatch>,
    pub care_and_environment_logs: Vec<CareAndEnvironmentLog>,
    pub harvest_and_sauce_batches: Vec<HarvestAndSauceBatch>,
}

// ---- Conversion helpers ----

macro_rules! impl_roundtrip_convert {
    ($ffi:ident, $core:ident, { $($field:ident),* $(,)? }) => {
        impl From<core::$core> for $ffi {
            fn from(v: core::$core) -> Self {
                Self { $($field: v.$field),* }
            }
        }
        impl From<$ffi> for core::$core {
            fn from(v: $ffi) -> Self {
                Self { $($field: v.$field),* }
            }
        }
    };
}

impl_roundtrip_convert!(Variety, Variety, {
    id, name, species, origin, heat_shu_min, heat_shu_max, days_to_maturity, description, created_at
});
impl_roundtrip_convert!(NewVariety, NewVariety, {
    name, species, origin, heat_shu_min, heat_shu_max, days_to_maturity, description
});
impl_roundtrip_convert!(CrossEvent, CrossEvent, {
    id, code, seed_parent_variety_id, pollen_parent_variety_id, seed_parent_plant_id,
    pollen_parent_plant_id, target_generation, blossom_tag, cross_date, pollination_method,
    fruit_set, notes, created_at
});
impl_roundtrip_convert!(NewCrossEvent, NewCrossEvent, {
    code, seed_parent_variety_id, pollen_parent_variety_id, seed_parent_plant_id,
    pollen_parent_plant_id, target_generation, blossom_tag, cross_date, pollination_method,
    fruit_set, notes
});
impl_roundtrip_convert!(Plant, Plant, {
    id, variety_id, cross_event_id, label, generation, pot_size, location_zone, qr_slug,
    planted_date, status, notes, created_at
});
impl_roundtrip_convert!(NewPlant, NewPlant, {
    variety_id, cross_event_id, label, generation, pot_size, location_zone, qr_slug,
    planted_date, status, notes
});
impl_roundtrip_convert!(PodPhenotype, PodPhenotype, {
    id, plant_id, recorded_date, photo_paths, color_transitions, shape, length_mm, width_mm,
    wall_thickness, heat_rating_1_10, flavor_notes, aroma_notes, created_at
});
impl_roundtrip_convert!(NewPodPhenotype, NewPodPhenotype, {
    plant_id, recorded_date, photo_paths, color_transitions, shape, length_mm, width_mm,
    wall_thickness, heat_rating_1_10, flavor_notes, aroma_notes
});
impl_roundtrip_convert!(SeedLot, SeedLot, {
    id, lot_code, variety_id, cross_event_id, source_plant_id, generation, harvest_date,
    isolation_method, seed_count, viability_pct, storage_location, notes, created_at
});
impl_roundtrip_convert!(NewSeedLot, NewSeedLot, {
    lot_code, variety_id, cross_event_id, source_plant_id, generation, harvest_date,
    isolation_method, seed_count, viability_pct, storage_location, notes
});
impl_roundtrip_convert!(GerminationBatch, GerminationBatch, {
    id, seed_lot_id, batch_code, method, started_date, seeds_sown, seeds_sprouted,
    first_sprout_date, temp_c, notes, created_at
});
impl_roundtrip_convert!(NewGerminationBatch, NewGerminationBatch, {
    seed_lot_id, batch_code, method, started_date, seeds_sown, seeds_sprouted,
    first_sprout_date, temp_c, notes
});
impl_roundtrip_convert!(CareAndEnvironmentLog, CareAndEnvironmentLog, {
    id, plant_id, location_zone, logged_at, log_type, temp_c, humidity_pct, ph, ec_ms, ppfd,
    nutrient_mix, notes, created_at
});
impl_roundtrip_convert!(NewCareAndEnvironmentLog, NewCareAndEnvironmentLog, {
    plant_id, location_zone, logged_at, log_type, temp_c, humidity_pct, ph, ec_ms, ppfd,
    nutrient_mix, notes
});
impl_roundtrip_convert!(HarvestAndSauceBatch, HarvestAndSauceBatch, {
    id, batch_code, harvest_date, batch_type, plant_id, pod_count, weight_grams, ingredients,
    fermentation_days, final_ph, bottles_yielded, heat_rating_1_10, tasting_notes, created_at
});
impl_roundtrip_convert!(NewHarvestAndSauceBatch, NewHarvestAndSauceBatch, {
    batch_code, harvest_date, batch_type, plant_id, pod_count, weight_grams, ingredients,
    fermentation_days, final_ph, bottles_yielded, heat_rating_1_10, tasting_notes
});
impl_roundtrip_convert!(QrLabelItem, QrLabelItem, {
    title, subtitle, generation, zone, qr_slug
});

// ---- Top-level utility functions ----

#[uniffi::export]
pub fn generate_qr_label_sheet_pdf(items: Vec<QrLabelItem>) -> Result<Vec<u8>, FfiError> {
    let core_items: Vec<core::QrLabelItem> = items.into_iter().map(Into::into).collect();
    Ok(core::generate_qr_label_sheet_pdf(&core_items)?)
}

#[uniffi::export]
pub fn latest_schema_version() -> i64 {
    core::LATEST_SCHEMA_VERSION
}

// ---- Database Object ----

#[derive(uniffi::Object)]
pub struct PepperDatabase {
    inner: core::PepperDatabase,
}

#[uniffi::export]
impl PepperDatabase {
    #[uniffi::constructor]
    pub fn open(path: String) -> Result<Arc<Self>, FfiError> {
        Ok(Arc::new(Self {
            inner: core::PepperDatabase::open(path)?,
        }))
    }

    #[uniffi::constructor]
    pub fn open_in_memory() -> Result<Arc<Self>, FfiError> {
        Ok(Arc::new(Self {
            inner: core::PepperDatabase::open_in_memory()?,
        }))
    }

    pub fn schema_version(&self) -> Result<i64, FfiError> {
        Ok(self.inner.schema_version()?)
    }

    // Varieties
    pub fn create_variety(&self, input: NewVariety) -> Result<Variety, FfiError> {
        Ok(self.inner.create_variety(&input.into())?.into())
    }
    pub fn get_variety(&self, id: i64) -> Result<Variety, FfiError> {
        Ok(self.inner.get_variety(id)?.into())
    }
    pub fn list_varieties(&self) -> Result<Vec<Variety>, FfiError> {
        Ok(self.inner.list_varieties()?.into_iter().map(Into::into).collect())
    }
    pub fn update_variety(&self, variety: Variety) -> Result<Variety, FfiError> {
        Ok(self.inner.update_variety(&variety.into())?.into())
    }
    pub fn delete_variety(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_variety(id)?)
    }

    // Cross events
    pub fn create_cross_event(&self, input: NewCrossEvent) -> Result<CrossEvent, FfiError> {
        Ok(self.inner.create_cross_event(&input.into())?.into())
    }
    pub fn get_cross_event(&self, id: i64) -> Result<CrossEvent, FfiError> {
        Ok(self.inner.get_cross_event(id)?.into())
    }
    pub fn list_cross_events(&self) -> Result<Vec<CrossEvent>, FfiError> {
        Ok(self.inner.list_cross_events()?.into_iter().map(Into::into).collect())
    }
    pub fn update_cross_event(&self, event: CrossEvent) -> Result<CrossEvent, FfiError> {
        Ok(self.inner.update_cross_event(&event.into())?.into())
    }
    pub fn delete_cross_event(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_cross_event(id)?)
    }

    // Plants
    pub fn create_plant(&self, input: NewPlant) -> Result<Plant, FfiError> {
        Ok(self.inner.create_plant(&input.into())?.into())
    }
    pub fn get_plant(&self, id: i64) -> Result<Plant, FfiError> {
        Ok(self.inner.get_plant(id)?.into())
    }
    pub fn get_plant_by_qr_slug(&self, qr_slug: String) -> Result<Option<Plant>, FfiError> {
        Ok(self.inner.get_plant_by_qr_slug(&qr_slug)?.map(Into::into))
    }
    pub fn list_plants(
        &self,
        generation_filter: Option<String>,
        zone_filter: Option<String>,
        search_query: Option<String>,
    ) -> Result<Vec<Plant>, FfiError> {
        Ok(self
            .inner
            .list_plants(
                generation_filter.as_deref(),
                zone_filter.as_deref(),
                search_query.as_deref(),
            )?
            .into_iter()
            .map(Into::into)
            .collect())
    }
    pub fn update_plant(&self, plant: Plant) -> Result<Plant, FfiError> {
        Ok(self.inner.update_plant(&plant.into())?.into())
    }
    pub fn delete_plant(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_plant(id)?)
    }

    // Pod phenotypes
    pub fn create_pod_phenotype(&self, input: NewPodPhenotype) -> Result<PodPhenotype, FfiError> {
        Ok(self.inner.create_pod_phenotype(&input.into())?.into())
    }
    pub fn get_pod_phenotype(&self, id: i64) -> Result<PodPhenotype, FfiError> {
        Ok(self.inner.get_pod_phenotype(id)?.into())
    }
    pub fn list_pod_phenotypes(&self, plant_id: Option<i64>) -> Result<Vec<PodPhenotype>, FfiError> {
        Ok(self
            .inner
            .list_pod_phenotypes(plant_id)?
            .into_iter()
            .map(Into::into)
            .collect())
    }
    pub fn update_pod_phenotype(&self, item: PodPhenotype) -> Result<PodPhenotype, FfiError> {
        Ok(self.inner.update_pod_phenotype(&item.into())?.into())
    }
    pub fn delete_pod_phenotype(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_pod_phenotype(id)?)
    }

    // Seed lots
    pub fn create_seed_lot(&self, input: NewSeedLot) -> Result<SeedLot, FfiError> {
        Ok(self.inner.create_seed_lot(&input.into())?.into())
    }
    pub fn get_seed_lot(&self, id: i64) -> Result<SeedLot, FfiError> {
        Ok(self.inner.get_seed_lot(id)?.into())
    }
    pub fn list_seed_lots(&self) -> Result<Vec<SeedLot>, FfiError> {
        Ok(self.inner.list_seed_lots()?.into_iter().map(Into::into).collect())
    }
    pub fn update_seed_lot(&self, lot: SeedLot) -> Result<SeedLot, FfiError> {
        Ok(self.inner.update_seed_lot(&lot.into())?.into())
    }
    pub fn delete_seed_lot(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_seed_lot(id)?)
    }

    // Germination batches
    pub fn create_germination_batch(
        &self,
        input: NewGerminationBatch,
    ) -> Result<GerminationBatch, FfiError> {
        Ok(self.inner.create_germination_batch(&input.into())?.into())
    }
    pub fn get_germination_batch(&self, id: i64) -> Result<GerminationBatch, FfiError> {
        Ok(self.inner.get_germination_batch(id)?.into())
    }
    pub fn list_germination_batches(
        &self,
        seed_lot_id: Option<i64>,
    ) -> Result<Vec<GerminationBatch>, FfiError> {
        Ok(self
            .inner
            .list_germination_batches(seed_lot_id)?
            .into_iter()
            .map(Into::into)
            .collect())
    }
    pub fn update_germination_batch(
        &self,
        batch: GerminationBatch,
    ) -> Result<GerminationBatch, FfiError> {
        Ok(self.inner.update_germination_batch(&batch.into())?.into())
    }
    pub fn delete_germination_batch(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_germination_batch(id)?)
    }

    // Care & environment logs
    pub fn create_care_log(
        &self,
        input: NewCareAndEnvironmentLog,
    ) -> Result<CareAndEnvironmentLog, FfiError> {
        Ok(self.inner.create_care_log(&input.into())?.into())
    }
    pub fn get_care_log(&self, id: i64) -> Result<CareAndEnvironmentLog, FfiError> {
        Ok(self.inner.get_care_log(id)?.into())
    }
    pub fn list_care_logs(
        &self,
        plant_id: Option<i64>,
    ) -> Result<Vec<CareAndEnvironmentLog>, FfiError> {
        Ok(self
            .inner
            .list_care_logs(plant_id)?
            .into_iter()
            .map(Into::into)
            .collect())
    }
    pub fn update_care_log(
        &self,
        log: CareAndEnvironmentLog,
    ) -> Result<CareAndEnvironmentLog, FfiError> {
        Ok(self.inner.update_care_log(&log.into())?.into())
    }
    pub fn delete_care_log(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_care_log(id)?)
    }

    // Harvest & sauce batches
    pub fn create_harvest_batch(
        &self,
        input: NewHarvestAndSauceBatch,
    ) -> Result<HarvestAndSauceBatch, FfiError> {
        Ok(self.inner.create_harvest_batch(&input.into())?.into())
    }
    pub fn get_harvest_batch(&self, id: i64) -> Result<HarvestAndSauceBatch, FfiError> {
        Ok(self.inner.get_harvest_batch(id)?.into())
    }
    pub fn list_harvest_batches(
        &self,
        plant_id: Option<i64>,
    ) -> Result<Vec<HarvestAndSauceBatch>, FfiError> {
        Ok(self
            .inner
            .list_harvest_batches(plant_id)?
            .into_iter()
            .map(Into::into)
            .collect())
    }
    pub fn update_harvest_batch(
        &self,
        batch: HarvestAndSauceBatch,
    ) -> Result<HarvestAndSauceBatch, FfiError> {
        Ok(self.inner.update_harvest_batch(&batch.into())?.into())
    }
    pub fn delete_harvest_batch(&self, id: i64) -> Result<bool, FfiError> {
        Ok(self.inner.delete_harvest_batch(id)?)
    }

    // Backups & exports
    pub fn build_backup(&self) -> Result<LedgerBackup, FfiError> {
        let b = core::build_backup(&self.inner)?;
        Ok(LedgerBackup {
            schema_version: b.schema_version,
            exported_at: b.exported_at,
            varieties: b.varieties.into_iter().map(Into::into).collect(),
            cross_events: b.cross_events.into_iter().map(Into::into).collect(),
            plants: b.plants.into_iter().map(Into::into).collect(),
            pod_phenotypes: b.pod_phenotypes.into_iter().map(Into::into).collect(),
            seed_lots: b.seed_lots.into_iter().map(Into::into).collect(),
            germination_batches: b.germination_batches.into_iter().map(Into::into).collect(),
            care_and_environment_logs: b
                .care_and_environment_logs
                .into_iter()
                .map(Into::into)
                .collect(),
            harvest_and_sauce_batches: b
                .harvest_and_sauce_batches
                .into_iter()
                .map(Into::into)
                .collect(),
        })
    }

    pub fn export_json(&self) -> Result<String, FfiError> {
        Ok(core::export_json(&self.inner)?)
    }

    pub fn export_plants_csv(&self) -> Result<String, FfiError> {
        Ok(core::export_plants_csv(&self.inner)?)
    }

    pub fn export_full_csv(&self) -> Result<String, FfiError> {
        Ok(core::export_full_csv(&self.inner)?)
    }
}
