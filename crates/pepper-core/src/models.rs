use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct NewVariety {
    pub name: String,
    pub species: String,
    pub origin: String,
    pub heat_shu_min: Option<i64>,
    pub heat_shu_max: Option<i64>,
    pub days_to_maturity: Option<i64>,
    pub description: String,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct CrossEvent {
    pub id: i64,
    pub code: String,
    pub seed_parent_variety_id: Option<i64>,
    pub pollen_parent_variety_id: Option<i64>,
    pub seed_parent_plant_id: Option<i64>,
    pub pollen_parent_plant_id: Option<i64>,
    pub target_generation: String, // F1..F8
    pub blossom_tag: String,
    pub cross_date: String,
    pub pollination_method: String,
    pub fruit_set: bool,
    pub notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Plant {
    pub id: i64,
    pub variety_id: Option<i64>,
    pub cross_event_id: Option<i64>,
    pub label: String,
    pub generation: String, // OP, F1..F8
    pub pot_size: String,
    pub location_zone: String,
    pub qr_slug: String,
    pub planted_date: String,
    pub status: String,
    pub notes: String,
    pub created_at: String,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct HarvestAndSauceBatch {
    pub id: i64,
    pub batch_code: String,
    pub harvest_date: String,
    pub batch_type: String, // harvest | fermented_sauce | fresh_sauce | powder | dried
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct QrLabelItem {
    pub title: String,
    pub subtitle: String,
    pub generation: String,
    pub zone: String,
    pub qr_slug: String,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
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
