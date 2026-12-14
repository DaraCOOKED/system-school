package com.pse.sob.materialrequest.common;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import com.lowagie.text.pdf.PdfReader;
import static org.assertj.core.api.Assertions.assertThat;

class ReportExportServiceTest {
    @Test void generatesReadableExcelAndPdfWithoutFormulaInjection() throws Exception {
        var data = Map.<String, Object>of(
                "from", LocalDate.of(2026, 12, 1), "to", LocalDate.of(2026, 12, 14),
                "lowStock", 1, "outOfStock", 0,
                "requests", List.of(Map.of("status", "APPROVED", "count", 2)),
                "mostRequested", List.of(Map.of("material_name", "=SUM(1,1)", "unit", "pcs", "request_count", 2, "requested_quantity", 3)),
                "activity", List.of(Map.of("day", "2026-12-14", "stock_in", 1, "stock_out", 1)),
                "consumption", List.of(Map.of("day", "2026-12-14", "transaction_count", 1, "quantity", 3)),
                "reorder", List.of(Map.of("name", "Paper A4", "unit", "bundle", "stock_quantity", 2,
                        "low_stock_threshold", 5, "recent_consumption", 3)));
        var service = new ReportExportService();
        byte[] excel = service.excel(data);
        try (var book = new XSSFWorkbook(new ByteArrayInputStream(excel))) {
            assertThat(book.getSheet("Summary")).isNotNull();
            assertThat(book.getSheet("Material Demand").getRow(1).getCell(0).getStringCellValue()).isEqualTo("'=SUM(1,1)");
            assertThat(book.getSheet("Requests").getRow(1).getCell(1).getNumericCellValue()).isEqualTo(2);
        }
        byte[] pdf = service.pdf(data);
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        try (var reader = new PdfReader(pdf)) { assertThat(reader.getNumberOfPages()).isGreaterThan(0); }
    }
}
