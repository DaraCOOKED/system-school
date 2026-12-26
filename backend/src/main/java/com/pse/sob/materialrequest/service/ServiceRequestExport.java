package com.pse.sob.materialrequest.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
class ServiceRequestExport {
    byte[] excel(List<Map<String, Object>> requests) {
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Requests");
            var header = sheet.createRow(0);
            String[] columns = {"Reference", "Requester", "Email", "Summary", "Status", "Submitted UTC", "Decided UTC", "Response", "Form answers (JSON)"};
            for (int column = 0; column < columns.length; column++) header.createCell(column).setCellValue(columns[column]);
            int index = 1;
            for (var request : requests) {
                var row = sheet.createRow(index++);
                Object[] values = {
                    ServiceRequestService.reference((String) request.get("service_code"), ((Number) request.get("id")).longValue()),
                    request.get("requester_name"), request.get("requester_email"), request.get("summary"),
                    request.get("status"), request.get("created_at"), request.get("decided_at"), request.get("decision_reason"),
                    request.get("answers")
                };
                for (int column = 0; column < values.length; column++) row.createCell(column).setCellValue(safe(values[column]));
            }
            for (int column = 0; column < columns.length; column++) sheet.setColumnWidth(column, 24 * 256);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException failure) {
            throw new IllegalStateException("Could not prepare request export.", failure);
        }
    }

    private String safe(Object value) {
        String text = value == null ? "" : value.toString();
        return text.matches("^[\\s]*[=+@-].*") ? "'" + text : text;
    }
}
