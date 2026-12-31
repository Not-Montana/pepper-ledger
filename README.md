# Pepper Ledger

Local-first chili pepper breeding, phenotype tracking, seed inventory, and hot-sauce batch ledger built with Rust (`rusqlite`, `qrcode`, `printpdf`, `uniffi`) and a landscape tablet Android Jetpack Compose app.

## Workspace Layout

- `crates/pepper-core` — Bundled SQLite database, schema migrations, full CRUD + unit tests for:
  - `varieties`
  - `cross_events` (F1–F8 parentage & blossom tags)
  - `plants` (pot size, location zone, generation, QR slug)
  - `pod_phenotypes` (photo paths, color transitions, heat/flavor notes)
  - `seed_lots`
  - `germination_batches`
  - `care_and_environment_logs`
  - `harvest_and_sauce_batches`
  - Pure-Rust QR label sheet PDF generator (`qrcode` + `printpdf`)
  - Full JSON and CSV backup exporters
- `crates/pepper-ffi` — UniFFI proc-macro bindings (`uniffi::setup_scaffolding!()`, no `.udl` file) + `uniffi-bindgen` binary behind the `bindgen` feature.
- `android/` — Material 3 landscape split-pane Jetpack Compose app (API 29+) with CameraX + ML Kit QR scanning, rear-camera pod photo capture saved to internal storage, and Android `PrintManager` / share integration.
- `.github/workflows/build-android-apk.yml` — CI pipeline using `cargo-ndk` (NDK r28) and Gradle `assembleDebug`.

## Local Rust Tests

```bash
cargo test --workspace
```

## Building Android Native Libs & Bindings

```bash
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/28.0.13004108
cargo ndk -t arm64-v8a -t x86_64 -p 29 -o android/app/src/main/jniLibs build --release -p pepper-ffi
cargo run -p pepper-ffi --features bindgen --bin uniffi-bindgen -- \
  generate \
  --library android/app/src/main/jniLibs/arm64-v8a/libpepper_ffi.so \
  --language kotlin \
  --out-dir android/app/src/main/java
cd android && gradle assembleDebug
```
