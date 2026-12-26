package com.pse.sob.materialrequest.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
class ServiceRequestExport {
    byte[] report(List<Map<String, Object>> requests, Map<String, Object> analytics,
            List<Map<String, Object>> movements) {
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(excel(requests)));
             var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Analytics");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("Metric"); header.createCell(1).setCellValue("Category");
            header.createCell(2).setCellValue("Value");
            int rowIndex = 1;
            for (var entry : analytics.entrySet()) {
                if (entry.getValue() instanceof List<?> values) {
                    for (var item : values) {
                        if (!(item instanceof Map<?, ?> metric)) continue;
                        var row = sheet.createRow(rowIndex++);
                        row.createCell(0).setCellValue(safe(entry.getKey()));
                        row.createCell(1).setCellValue(safe(metric.get("label")));
                        row.createCell(2).setCellValue(safe(metric.get("total")));
                    }
                } else if (entry.getValue() instanceof Map<?, ?> values) {
                    for (var metric : values.entrySet()) {
                        var row = sheet.createRow(rowIndex++);
                        row.createCell(0).setCellValue(safe(entry.getKey()));
                        row.createCell(1).setCellValue(safe(metric.getKey()));
                        row.createCell(2).setCellValue(safe(metric.getValue()));
                    }
                } else {
                    var row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(safe(entry.getKey()));
                    row.createCell(2).setCellValue(safe(entry.getValue()));
                }
            }
            if (!movements.isEmpty()) {
                var movementSheet = workbook.createSheet("File movements");
                String[] fields = {"reference", "title", "action", "request_id", "actor_name", "occurred_at", "location"};
                var movementHeader = movementSheet.createRow(0);
                for (int column = 0; column < fields.length; column++) movementHeader.createCell(column).setCellValue(fields[column]);
                for (int index = 0; index < movements.size(); index++) {
                    var row = movementSheet.createRow(index + 1);
                    for (int column = 0; column < fields.length; column++)
                        row.createCell(column).setCellValue(safe(movements.get(index).get(fields[column])));
                }
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException failure) {
            throw new IllegalStateException("Could not prepare report export.", failure);
        }
    }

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
