pub mod db;
pub mod error;
pub mod export;
pub mod migrations;
pub mod models;
pub mod qr_pdf;

pub use db::PepperDatabase;
pub use error::{PepperError, PepperResult};
pub use export::{build_backup, export_full_csv, export_json, export_plants_csv};
pub use migrations::LATEST_SCHEMA_VERSION;
pub use models::*;
pub use qr_pdf::generate_qr_label_sheet_pdf;

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_db() -> PepperDatabase {
        PepperDatabase::open_in_memory().expect("open in-memory db")
    }

    #[test]
    fn migrations_apply_and_report_latest_version() {
        let db = sample_db();
        assert_eq!(db.schema_version().unwrap(), LATEST_SCHEMA_VERSION);
    }

    #[test]
    fn crud_varieties() {
        let db = sample_db();
        let mut v = db
            .create_variety(&NewVariety {
                name: "Carolina Reaper".into(),
                species: "Capsicum chinense".into(),
                origin: "South Carolina".into(),
                heat_shu_min: Some(1_400_000),
                heat_shu_max: Some(2_200_000),
                days_to_maturity: Some(100),
                description: "Stinger tail superhot".into(),
            })
            .unwrap();
        assert_eq!(db.list_varieties().unwrap().len(), 1);
        assert_eq!(db.get_variety(v.id).unwrap().name, "Carolina Reaper");

        v.description = "Updated description".into();
        db.update_variety(&v).unwrap();
        assert_eq!(db.get_variety(v.id).unwrap().description, "Updated description");

        assert!(db.delete_variety(v.id).unwrap());
        assert!(db.list_varieties().unwrap().is_empty());
    }

    #[test]
    fn crud_cross_events_and_plants() {
        let db = sample_db();
        let v1 = db
            .create_variety(&NewVariety {
                name: "Sugar Rush Peach".into(),
                species: "Capsicum baccatum".into(),
                origin: "Wales".into(),
                heat_shu_min: Some(50_000),
                heat_shu_max: Some(100_000),
                days_to_maturity: Some(95),
                description: "Sweet fruity".into(),
            })
            .unwrap();
        let v2 = db
            .create_variety(&NewVariety {
                name: "Aji Charapita".into(),
                species: "Capsicum chinense".into(),
                origin: "Peru".into(),
                heat_shu_min: Some(30_000),
                heat_shu_max: Some(50_000),
                days_to_maturity: Some(90),
                description: "Tiny citrus pods".into(),
            })
            .unwrap();

        let mut cross = db
            .create_cross_event(&NewCrossEvent {
                code: "SRP-x-AC-2026-01".into(),
                seed_parent_variety_id: Some(v1.id),
                pollen_parent_variety_id: Some(v2.id),
                seed_parent_plant_id: None,
                pollen_parent_plant_id: None,
                target_generation: "F1".into(),
                blossom_tag: "YLW-04".into(),
                cross_date: "2026-05-12".into(),
                pollination_method: "hand-pollinated".into(),
                fruit_set: false,
                notes: "Bagged organza".into(),
            })
            .unwrap();
        cross.fruit_set = true;
        db.update_cross_event(&cross).unwrap();
        assert!(db.get_cross_event(cross.id).unwrap().fruit_set);

        let mut plant = db
            .create_plant(&NewPlant {
                variety_id: Some(v1.id),
                cross_event_id: Some(cross.id),
                label: "Peach Charapita #1".into(),
                generation: "F1".into(),
                pot_size: "5 gal".into(),
                location_zone: "Greenhouse A".into(),
                qr_slug: "PL-2026-F1-001".into(),
                planted_date: "2026-06-01".into(),
                status: "active".into(),
                notes: "Vigorous branching".into(),
            })
            .unwrap();
        assert_eq!(
            db.get_plant_by_qr_slug("PL-2026-F1-001")
                .unwrap()
                .unwrap()
                .id,
            plant.id
        );
        assert_eq!(db.list_plants(Some("F1"), None, None).unwrap().len(), 1);
        assert_eq!(db.list_plants(Some("F2"), None, None).unwrap().len(), 0);
        assert_eq!(
            db.list_plants(None, Some("Greenhouse A"), Some("charapita"))
                .unwrap()
                .len(),
            1
        );

        plant.location_zone = "Patio South".into();
        db.update_plant(&plant).unwrap();
        assert_eq!(db.get_plant(plant.id).unwrap().location_zone, "Patio South");

        assert!(db.delete_plant(plant.id).unwrap());
        assert!(db.delete_cross_event(cross.id).unwrap());
        assert!(db.list_cross_events().unwrap().is_empty());
    }

    #[test]
    fn crud_phenotypes_seeds_germination_care_and_harvest() {
        let db = sample_db();
        let plant = db
            .create_plant(&NewPlant {
                variety_id: None,
                cross_event_id: None,
                label: "Ghost Tiger #3".into(),
                generation: "F3".into(),
                pot_size: "7 gal".into(),
                location_zone: "Tent 2".into(),
                qr_slug: "PL-GT-F3-003".into(),
                planted_date: "2026-04-01".into(),
                status: "fruiting".into(),
                notes: "".into(),
            })
            .unwrap();

        // Pod Phenotype
        let mut pod = db
            .create_pod_phenotype(&NewPodPhenotype {
                plant_id: plant.id,
                recorded_date: "2026-07-15".into(),
                photo_paths: vec!["/data/pods/p1.jpg".into(), "/data/pods/p2.jpg".into()],
                color_transitions: "green -> purple blush -> peach".into(),
                shape: "elongated ribbed".into(),
                length_mm: Some(68.5),
                width_mm: Some(24.0),
                wall_thickness: "medium".into(),
                heat_rating_1_10: Some(9),
                flavor_notes: "citrus, smoky".into(),
                aroma_notes: "floral".into(),
            })
            .unwrap();
        pod.heat_rating_1_10 = Some(8);
        db.update_pod_phenotype(&pod).unwrap();
        assert_eq!(db.list_pod_phenotypes(Some(plant.id)).unwrap().len(), 1);
        assert_eq!(db.get_pod_phenotype(pod.id).unwrap().photo_paths.len(), 2);

        // Seed Lot
        let mut lot = db
            .create_seed_lot(&NewSeedLot {
                lot_code: "SL-GT-F4-2026A".into(),
                variety_id: None,
                cross_event_id: None,
                source_plant_id: Some(plant.id),
                generation: "F4".into(),
                harvest_date: "2026-08-01".into(),
                isolation_method: "organza bag".into(),
                seed_count: 120,
                viability_pct: Some(94.5),
                storage_location: "Fridge Drawer B".into(),
                notes: "Silica dried".into(),
            })
            .unwrap();
        lot.seed_count = 110;
        db.update_seed_lot(&lot).unwrap();
        assert_eq!(db.get_seed_lot(lot.id).unwrap().seed_count, 110);

        // Germination Batch
        let mut germ = db
            .create_germination_batch(&NewGerminationBatch {
                seed_lot_id: lot.id,
                batch_code: "GB-2026-01".into(),
                method: "paper towel".into(),
                started_date: "2026-09-01".into(),
                seeds_sown: 10,
                seeds_sprouted: 0,
                first_sprout_date: None,
                temp_c: Some(28.0),
                notes: "Heat mat".into(),
            })
            .unwrap();
        germ.seeds_sprouted = 9;
        germ.first_sprout_date = Some("2026-09-07".into());
        db.update_germination_batch(&germ).unwrap();
        assert_eq!(db.list_germination_batches(Some(lot.id)).unwrap()[0].seeds_sprouted, 9);

        // Care & Environment Log
        let mut care = db
            .create_care_log(&NewCareAndEnvironmentLog {
                plant_id: Some(plant.id),
                location_zone: "Tent 2".into(),
                logged_at: "2026-07-16T08:30:00Z".into(),
                log_type: "fertigation".into(),
                temp_c: Some(25.4),
                humidity_pct: Some(61.0),
                ph: Some(6.1),
                ec_ms: Some(2.1),
                ppfd: Some(680.0),
                nutrient_mix: "Masterblend 2:1:2".into(),
                notes: "Healthy canopy".into(),
            })
            .unwrap();
        care.notes = "Added CalMag".into();
        db.update_care_log(&care).unwrap();
        assert_eq!(db.list_care_logs(Some(plant.id)).unwrap()[0].notes, "Added CalMag");

        // Harvest & Sauce Batch
        let mut harvest = db
            .create_harvest_batch(&NewHarvestAndSauceBatch {
                batch_code: "HS-2026-001".into(),
                harvest_date: "2026-08-10".into(),
                batch_type: "fermented_sauce".into(),
                plant_id: Some(plant.id),
                pod_count: 24,
                weight_grams: 340.5,
                ingredients: "pods, garlic, mango, 3% brine".into(),
                fermentation_days: Some(21),
                final_ph: Some(3.4),
                bottles_yielded: Some(4),
                heat_rating_1_10: Some(8),
                tasting_notes: "Bright, tangy, slow burn".into(),
            })
            .unwrap();
        harvest.bottles_yielded = Some(5);
        db.update_harvest_batch(&harvest).unwrap();
        assert_eq!(db.get_harvest_batch(harvest.id).unwrap().bottles_yielded, Some(5));

        // Exporters
        let json = export_json(&db).unwrap();
        let parsed: LedgerBackup = serde_json::from_str(&json).unwrap();
        assert_eq!(parsed.plants.len(), 1);
        assert_eq!(parsed.pod_phenotypes.len(), 1);
        assert_eq!(parsed.seed_lots.len(), 1);
        assert_eq!(parsed.germination_batches.len(), 1);
        assert_eq!(parsed.care_and_environment_logs.len(), 1);
        assert_eq!(parsed.harvest_and_sauce_batches.len(), 1);

        let plants_csv = export_plants_csv(&db).unwrap();
        assert!(plants_csv.contains("PL-GT-F3-003"));
        let full_csv = export_full_csv(&db).unwrap();
        assert!(full_csv.contains("harvest_and_sauce_batches"));

        // Clean deletes
        assert!(db.delete_harvest_batch(harvest.id).unwrap());
        assert!(db.delete_care_log(care.id).unwrap());
        assert!(db.delete_germination_batch(germ.id).unwrap());
        assert!(db.delete_seed_lot(lot.id).unwrap());
        assert!(db.delete_pod_phenotype(pod.id).unwrap());
    }

    #[test]
    fn qr_pdf_sheet_generates_valid_pdf_bytes() {
        let items: Vec<QrLabelItem> = (1..=12)
            .map(|i| QrLabelItem {
                title: format!("Pepper Plant #{i}"),
                subtitle: "Sugar Rush Peach".into(),
                generation: format!("F{}", (i % 8) + 1),
                zone: "Greenhouse A".into(),
                qr_slug: format!("PL-2026-{i:03}"),
            })
            .collect();
        let pdf = generate_qr_label_sheet_pdf(&items).unwrap();
        assert!(pdf.starts_with(b"%PDF-"));
        assert!(pdf.len() > 2_000);
    }
}
