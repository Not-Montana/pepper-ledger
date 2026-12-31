use std::io::BufWriter;

use printpdf::path::{PaintMode, WindingOrder};
use printpdf::{BuiltinFont, Color, Line, Mm, PdfDocument, Point, Polygon, Rgb};
use qrcode::{Color as QrColor, QrCode};

use crate::error::{PepperError, PepperResult};
use crate::models::QrLabelItem;

/// Generates a printable US Letter (215.9 x 279.4 mm) PDF sheet containing a 2 x 5 grid
/// of pot/stake QR code labels. Returns the raw PDF bytes.
pub fn generate_qr_label_sheet_pdf(items: &[QrLabelItem]) -> PepperResult<Vec<u8>> {
    if items.is_empty() {
        return Err(PepperError::Validation(
            "cannot generate QR label sheet with zero items".to_string(),
        ));
    }

    let page_w = 215.9_f32;
    let page_h = 279.4_f32;
    let margin_x = 10.0_f32;
    let margin_y = 12.0_f32;
    let cols = 2_usize;
    let rows = 5_usize;
    let per_page = cols * rows;
    let gap_x = 6.0_f32;
    let gap_y = 5.0_f32;

    let label_w = (page_w - 2.0 * margin_x - gap_x * (cols as f32 - 1.0)) / cols as f32;
    let label_h = (page_h - 2.0 * margin_y - gap_y * (rows as f32 - 1.0)) / rows as f32;

    let (doc, first_page, first_layer) =
        PdfDocument::new("Pepper Ledger QR Labels", Mm(page_w), Mm(page_h), "Labels");

    let font_bold = doc
        .add_builtin_font(BuiltinFont::HelveticaBold)
        .map_err(|e| PepperError::PdfGeneration(e.to_string()))?;
    let font_regular = doc
        .add_builtin_font(BuiltinFont::Helvetica)
        .map_err(|e| PepperError::PdfGeneration(e.to_string()))?;

    let black = Color::Rgb(Rgb::new(0.08, 0.08, 0.08, None));
    let border_gray = Color::Rgb(Rgb::new(0.65, 0.65, 0.65, None));
    let accent = Color::Rgb(Rgb::new(0.75, 0.22, 0.12, None));

    for (chunk_idx, chunk) in items.chunks(per_page).enumerate() {
        let (page_idx, layer_idx) = if chunk_idx == 0 {
            (first_page, first_layer)
        } else {
            doc.add_page(Mm(page_w), Mm(page_h), format!("Labels {}", chunk_idx + 1))
        };
        let layer = doc.get_page(page_idx).get_layer(layer_idx);

        for (i, item) in chunk.iter().enumerate() {
            let col = i % cols;
            let row = i / cols;

            let x0 = margin_x + col as f32 * (label_w + gap_x);
            let y_top = page_h - margin_y - row as f32 * (label_h + gap_y);
            let y0 = y_top - label_h;

            // Label cut border
            layer.set_outline_color(border_gray.clone());
            layer.set_outline_thickness(0.6);
            let border = Line {
                points: vec![
                    (Point::new(Mm(x0), Mm(y0)), false),
                    (Point::new(Mm(x0 + label_w), Mm(y0)), false),
                    (Point::new(Mm(x0 + label_w), Mm(y_top)), false),
                    (Point::new(Mm(x0), Mm(y_top)), false),
                ],
                is_closed: true,
            };
            layer.add_line(border);

            // Render QR code as crisp vector squares on the left side of the label
            let qr = QrCode::new(item.qr_slug.as_bytes())
                .map_err(|e| PepperError::PdfGeneration(format!("qr encode failed: {e}")))?;
            let width = qr.width();
            let qr_box_mm = (label_h - 8.0).min(38.0);
            let quiet = 1.5_f32;
            let module_mm = (qr_box_mm - 2.0 * quiet) / width as f32;
            let qr_origin_x = x0 + 4.0 + quiet;
            let qr_origin_y = y0 + (label_h - qr_box_mm) * 0.5 + quiet;

            layer.set_fill_color(black.clone());
            let modules = qr.to_colors();
            for r in 0..width {
                for c in 0..width {
                    if modules[r * width + c] == QrColor::Dark {
                        let mx = qr_origin_x + c as f32 * module_mm;
                        let my = qr_origin_y + (width - 1 - r) as f32 * module_mm;
                        let poly = Polygon {
                            rings: vec![vec![
                                (Point::new(Mm(mx), Mm(my)), false),
                                (Point::new(Mm(mx + module_mm), Mm(my)), false),
                                (Point::new(Mm(mx + module_mm), Mm(my + module_mm)), false),
                                (Point::new(Mm(mx), Mm(my + module_mm)), false),
                            ]],
                            mode: PaintMode::Fill,
                            winding_order: WindingOrder::NonZero,
                        };
                        layer.add_polygon(poly);
                    }
                }
            }

            // Text block to the right of the QR code
            let tx = x0 + 4.0 + qr_box_mm + 4.0;
            layer.set_fill_color(accent.clone());
            layer.use_text(
                truncate_chars(&item.generation, 12),
                9.5,
                Mm(tx),
                Mm(y_top - 8.5),
                &font_bold,
            );

            layer.set_fill_color(black.clone());
            layer.use_text(
                truncate_chars(&item.title, 22),
                11.0,
                Mm(tx),
                Mm(y_top - 15.0),
                &font_bold,
            );
            layer.use_text(
                truncate_chars(&item.subtitle, 28),
                8.5,
                Mm(tx),
                Mm(y_top - 21.5),
                &font_regular,
            );
            layer.use_text(
                format!("Zone: {}", truncate_chars(&item.zone, 20)),
                8.5,
                Mm(tx),
                Mm(y_top - 28.0),
                &font_regular,
            );
            layer.use_text(
                format!("QR: {}", truncate_chars(&item.qr_slug, 24)),
                7.5,
                Mm(tx),
                Mm(y0 + 7.5),
                &font_regular,
            );
        }
    }

    let mut buffer = Vec::new();
    doc.save(&mut BufWriter::new(&mut buffer))
        .map_err(|e| PepperError::PdfGeneration(e.to_string()))?;
    Ok(buffer)
}

fn truncate_chars(s: &str, max_chars: usize) -> String {
    let count = s.chars().count();
    if count <= max_chars {
        s.to_string()
    } else {
        let mut out: String = s.chars().take(max_chars.saturating_sub(1)).collect();
        out.push('…');
        out
    }
}
