package com.pse.sob.materialrequest.common;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
class ReportExportService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Phnom_Penh");
    private static final Color BLUE = new Color(4, 74, 108);

    byte[] excel(Map<String, Object> report) throws IOException {
        try (var book = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            CellStyle heading = book.createCellStyle();
            heading.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            heading.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            heading.setAlignment(HorizontalAlignment.CENTER);
            var font = book.createFont(); font.setBold(true); font.setColor(IndexedColors.WHITE.getIndex());
            heading.setFont(font);
            var summary = book.createSheet("Summary");
            row(summary, 0, "PSE Institute - School of Business");
            row(summary, 1, "Material activity report");
            row(summary, 2, "Period", report.get("from") + " to " + report.get("to"));
            row(summary, 3, "Generated", LocalDate.now(ZONE));
            row(summary, 5, "Submitted requests", sum(list(report, "requests"), "count"));
            row(summary, 6, "Current low stock materials", report.get("lowStock"));
            row(summary, 7, "Current out of stock materials", report.get("outOfStock"));
            row(summary, 9, "Source note", "Costing and Donation source balances are unavailable; legacy stock is unclassified.");
            summary.setColumnWidth(0, 8000); summary.setColumnWidth(1, 16000);
            table(book, "Requests", heading, new String[]{"Status", "Request count"}, list(report, "requests"), new String[]{"status", "count"});
            table(book, "Material Demand", heading, new String[]{"Material", "Unit", "Request count", "Requested quantity"}, list(report, "mostRequested"), new String[]{"material_name", "unit", "request_count", "requested_quantity"});
            table(book, "Stock Activity", heading, new String[]{"Date", "Stock in transactions", "Stock out transactions"}, list(report, "activity"), new String[]{"day", "stock_in", "stock_out"});
            table(book, "Consumption", heading, new String[]{"Date", "Stock out transactions", "Quantity (single material only)"}, list(report, "consumption"), new String[]{"day", "transaction_count", "quantity"});
            table(book, "Materials to Review", heading, new String[]{"Material", "Unit", "Current balance", "Reorder level", "Period consumption"}, list(report, "reorder"), new String[]{"name", "unit", "stock_quantity", "low_stock_threshold", "recent_consumption"});
            book.write(output); return output.toByteArray();
        }
    }

    byte[] pdf(Map<String, Object> report) throws IOException {
        var output = new ByteArrayOutputStream();
        var document = new Document(PageSize.A4, 42, 42, 45, 45);
        PdfWriter.getInstance(document, output);
        document.open();
        try {
            try (var stream = getClass().getResourceAsStream("/mail/pse-logo.png")) {
                if (stream != null) { Image logo = Image.getInstance(stream.readAllBytes()); logo.scaleToFit(120, 70); document.add(logo); }
            }
            document.add(new Paragraph("PSE Institute | School of Business", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, BLUE)));
            document.add(new Paragraph("Material Activity Report", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
            document.add(new Paragraph("Reporting period: " + report.get("from") + " to " + report.get("to")));
            document.add(new Paragraph("Generated: " + LocalDate.now(ZONE)));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Executive summary", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BLUE)));
            document.add(new Paragraph("Submitted requests: " + sum(list(report, "requests"), "count")
                    + "   |   Current low stock: " + report.get("lowStock")
                    + "   |   Current out of stock: " + report.get("outOfStock")));
            document.add(new Paragraph(" "));
            pdfTable(document, "Request status", new String[]{"Status", "Requests"}, list(report, "requests"), new String[]{"status", "count"});
            pdfTable(document, "Most requested materials", new String[]{"Material", "Unit", "Requests"}, list(report, "mostRequested"), new String[]{"material_name", "unit", "request_count"});
            pdfTable(document, "Materials requiring attention", new String[]{"Material", "Balance", "Reorder"}, list(report, "reorder"), new String[]{"name", "stock_quantity", "low_stock_threshold"});
            document.add(new Paragraph("Source limitation: existing stock has no verified Costing or Donation origin. No source totals are inferred.", FontFactory.getFont(FontFactory.HELVETICA, 9)));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Prepared by: ____________________    Reviewed by: ____________________"));
        } catch (com.lowagie.text.DocumentException exception) {
            throw new IOException("PDF report could not be generated.", exception);
        } finally { document.close(); }
        return output.toByteArray();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> list(Map<String, Object> report, String name) { return (List<Map<String, Object>>) report.get(name); }
    private long sum(List<Map<String, Object>> rows, String key) { return rows.stream().mapToLong(row -> ((Number) row.get(key)).longValue()).sum(); }
    private void row(Sheet sheet, int index, Object... values) {
        Row row = sheet.createRow(index);
        for (int i = 0; i < values.length; i++) {
            var cell = row.createCell(i); Object value = values[i];
            if (value instanceof Number number) cell.setCellValue(number.doubleValue());
            else cell.setCellValue(safe(String.valueOf(value)));
        }
    }
    private void table(XSSFWorkbook book, String name, CellStyle heading, String[] labels, List<Map<String, Object>> data, String[] keys) {
        Sheet sheet = book.createSheet(name); row(sheet, 0, (Object[]) labels);
        for (var cell : sheet.getRow(0)) cell.setCellStyle(heading);
        for (int i = 0; i < data.size(); i++) {
            Object[] values = new Object[keys.length];
            for (int j = 0; j < keys.length; j++) values[j] = data.get(i).get(keys[j]);
            row(sheet, i + 1, values);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, Math.max(1, data.size()), 0, labels.length - 1));
        for (int i = 0; i < labels.length; i++) sheet.setColumnWidth(i, i == 0 ? 10500 : 5000);
    }
    private String safe(String value) {
        if (value == null || value.equals("null")) return "";
        return value.matches("^[\\s]*[=+@-].*") ? "'" + value : value;
    }
    private void pdfTable(Document document, String title, String[] labels, List<Map<String, Object>> rows, String[] keys) {
        if (rows.isEmpty()) return;
        document.add(new Paragraph(title, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BLUE)));
        PdfPTable table = new PdfPTable(labels.length); table.setWidthPercentage(100); table.setSpacingBefore(5); table.setSpacingAfter(15);
        for (String label : labels) { PdfPCell cell = new PdfPCell(new Phrase(label, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE))); cell.setBackgroundColor(BLUE); cell.setPadding(6); table.addCell(cell); }
        table.setHeaderRows(1);
        for (var row : rows) for (String key : keys) { PdfPCell cell = new PdfPCell(new Phrase(safe(String.valueOf(row.get(key))), FontFactory.getFont(FontFactory.HELVETICA, 9))); cell.setPadding(5); table.addCell(cell); }
        document.add(table);
    }
}
