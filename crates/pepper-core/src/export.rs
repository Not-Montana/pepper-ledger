use chrono::Utc;
use csv::Writer;

use crate::db::PepperDatabase;
use crate::error::PepperResult;
use crate::models::LedgerBackup;

/// Builds a full structured snapshot of every table in the database.
pub fn build_backup(db: &PepperDatabase) -> PepperResult<LedgerBackup> {
    Ok(LedgerBackup {
        schema_version: db.schema_version()?,
        exported_at: Utc::now().to_rfc3339(),
        varieties: db.list_varieties()?,
        cross_events: db.list_cross_events()?,
        plants: db.list_plants(None, None, None)?,
        pod_phenotypes: db.list_pod_phenotypes(None)?,
        seed_lots: db.list_seed_lots()?,
        germination_batches: db.list_germination_batches(None)?,
        care_and_environment_logs: db.list_care_logs(None)?,
        harvest_and_sauce_batches: db.list_harvest_batches(None)?,
    })
}

/// Exports the full database as a pretty-printed JSON string.
pub fn export_json(db: &PepperDatabase) -> PepperResult<String> {
    let backup = build_backup(db)?;
    Ok(serde_json::to_string_pretty(&backup)?)
}

/// Exports plants (joined with summary metadata) as CSV.
pub fn export_plants_csv(db: &PepperDatabase) -> PepperResult<String> {
    let mut wtr = Writer::from_writer(Vec::new());
    wtr.write_record([
        "id",
        "label",
        "generation",
        "variety_id",
        "cross_event_id",
        "pot_size",
        "location_zone",
        "qr_slug",
        "planted_date",
        "status",
        "notes",
    ])?;
    for p in db.list_plants(None, None, None)? {
        wtr.write_record([
            p.id.to_string(),
            p.label,
            p.generation,
            opt_i64(p.variety_id),
            opt_i64(p.cross_event_id),
            p.pot_size,
            p.location_zone,
            p.qr_slug,
            p.planted_date,
            p.status,
            p.notes,
        ])?;
    }
    let bytes = wtr.into_inner().map_err(|e| {
        crate::error::PepperError::Serialization(format!("csv flush error: {e}"))
    })?;
    String::from_utf8(bytes)
        .map_err(|e| crate::error::PepperError::Serialization(format!("utf8 error: {e}")))
}

/// Exports every table into a single unified CSV backup (`table,id,payload_json`)
/// so spreadsheets and archive tools can ingest all records from one file.
pub fn export_full_csv(db: &PepperDatabase) -> PepperResult<String> {
    let backup = build_backup(db)?;
    let mut wtr = Writer::from_writer(Vec::new());
    wtr.write_record(["table", "id", "payload_json"])?;

    for row in &backup.varieties {
        wtr.write_record(["varieties", &row.id.to_string(), &serde_json::to_string(row)?])?;
    }
    for row in &backup.cross_events {
        wtr.write_record([
            "cross_events",
            &row.id.to_string(),
            &serde_json::to_string(row)?,
        ])?;
    }
    for row in &backup.plants {
        wtr.write_record(["plants", &row.id.to_string(), &serde_json::to_string(row)?])?;
    }
    for row in &backup.pod_phenotypes {
        wtr.write_record([
            "pod_phenotypes",
            &row.id.to_string(),
            &serde_json::to_string(row)?,
        ])?;
    }
    for row in &backup.seed_lots {
        wtr.write_record(["seed_lots", &row.id.to_string(), &serde_json::to_string(row)?])?;
    }
    for row in &backup.germination_batches {
        wtr.write_record([
            "germination_batches",
            &row.id.to_string(),
            &serde_json::to_string(row)?,
        ])?;
    }
    for row in &backup.care_and_environment_logs {
        wtr.write_record([
            "care_and_environment_logs",
            &row.id.to_string(),
            &serde_json::to_string(row)?,
        ])?;
    }
    for row in &backup.harvest_and_sauce_batches {
        wtr.write_record([
            "harvest_and_sauce_batches",
            &row.id.to_string(),
            &serde_json::to_string(row)?,
        ])?;
    }

    let bytes = wtr.into_inner().map_err(|e| {
        crate::error::PepperError::Serialization(format!("csv flush error: {e}"))
    })?;
    String::from_utf8(bytes)
        .map_err(|e| crate::error::PepperError::Serialization(format!("utf8 error: {e}")))
}

fn opt_i64(v: Option<i64>) -> String {
    v.map(|n| n.to_string()).unwrap_or_default()
}
