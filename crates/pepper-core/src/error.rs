use thiserror::Error;

#[derive(Debug, Error)]
pub enum PepperError {
    #[error("database error: {0}")]
    Database(String),

    #[error("record not found: {0}")]
    NotFound(String),

    #[error("validation error: {0}")]
    Validation(String),

    #[error("serialization error: {0}")]
    Serialization(String),

    #[error("qr/pdf error: {0}")]
    PdfGeneration(String),

    #[error("io error: {0}")]
    Io(String),
}

impl From<rusqlite::Error> for PepperError {
    fn from(err: rusqlite::Error) -> Self {
        match err {
            rusqlite::Error::QueryReturnedNoRows => {
                PepperError::NotFound("requested record not found".to_string())
            }
            other => PepperError::Database(other.to_string()),
        }
    }
}

impl From<serde_json::Error> for PepperError {
    fn from(err: serde_json::Error) -> Self {
        PepperError::Serialization(err.to_string())
    }
}

impl From<csv::Error> for PepperError {
    fn from(err: csv::Error) -> Self {
        PepperError::Serialization(err.to_string())
    }
}

impl From<std::io::Error> for PepperError {
    fn from(err: std::io::Error) -> Self {
        PepperError::Io(err.to_string())
    }
}

pub type PepperResult<T> = Result<T, PepperError>;
