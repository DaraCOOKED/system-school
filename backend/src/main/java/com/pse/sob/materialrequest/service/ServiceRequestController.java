package com.pse.sob.materialrequest.service;

import com.pse.sob.materialrequest.common.BusinessException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class ServiceRequestController {
    record Submission(Map<String, Object> answers) {}
    record Decision(String status, String reason) {}

    private final ServiceForms forms;
    private final ServiceRequestService service;
    private final ServiceRequestRepository repository;
    private final ServiceRequestExport export;
    private final ServiceAnalyticsRepository analytics;
    private final ArchiveDocumentService documents;

    ServiceRequestController(ServiceForms forms, ServiceRequestService service,
            ServiceRequestRepository repository, ServiceRequestExport export,
            ServiceAnalyticsRepository analytics, ArchiveDocumentService documents) {
        this.forms = forms; this.service = service; this.repository = repository; this.export = export;
        this.analytics = analytics; this.documents = documents;
    }

    @GetMapping("/admin/services/{code}/report.xlsx")
    ResponseEntity<byte[]> report(@PathVariable String code) {
        forms.get(code);
        var data = export.report(repository.export(code, new ServiceRequestRepository.Filter(
                        null, null, null, null, Map.of(), null, null)), analytics.analytics(code),
                code.equals("archived-files") ? documents.exportHistory() : List.of());
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + code + "-report.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }

    @GetMapping("/service-requests/{code}/form")
    ServiceForms.Form form(@PathVariable String code) { return forms.get(code); }

    @PostMapping("/service-requests/{code}")
    ServiceRequestService.Created submit(@PathVariable String code, @RequestBody Submission input, Authentication authentication) {
        return service.submit(code, input.answers(), authentication.getName());
    }

    @GetMapping("/admin/services/{code}/summary")
    Map<String, Object> summary(@PathVariable String code) {
        forms.get(code);
        var values = repository.summary(code);
        var result = new LinkedHashMap<String, Object>();
        for (var key : List.of("total", "pending", "approved", "rejected"))
            result.put(key, values.get(key) == null ? 0 : values.get(key));
        return result;
    }

    @GetMapping("/admin/services/{code}")
    List<Map<String, Object>> list(@PathVariable String code,
            @RequestParam(required = false) String status, @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String requestType, @RequestParam(required = false) String filingType,
            @RequestParam(required = false) String academicYear, @RequestParam(required = false) String role,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate eventFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate eventTo,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        forms.get(code);
        return repository.list(code, filter(status, search, from, to, page, size,
                requestType, filingType, academicYear, role, eventType, eventFrom, eventTo), page, size);
    }

    @GetMapping("/admin/services/{code}/export.xlsx")
    ResponseEntity<byte[]> excel(@PathVariable String code,
            @RequestParam(required = false) String status, @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String requestType, @RequestParam(required = false) String filingType,
            @RequestParam(required = false) String academicYear, @RequestParam(required = false) String role,
            @RequestParam(required = false) String eventType) {
        forms.get(code);
        var data = export.excel(repository.export(code, filter(status, search, from, to, 0, 20,
                requestType, filingType, academicYear, role, eventType, null, null)));
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + code + "-requests.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(data);
    }

    @GetMapping("/admin/services/{code}/{id}")
    Map<String, Object> detail(@PathVariable String code, @PathVariable long id) { return service.detail(code, id); }

    @PostMapping("/admin/services/{code}/{id}/decision")
    void decide(@PathVariable String code, @PathVariable long id, @RequestBody Decision input, Authentication authentication) {
        service.decide(code, id, input.status(), input.reason(), authentication.getName());
    }

    private ServiceRequestRepository.Filter filter(String status, String search, LocalDate from, LocalDate to,
            int page, int size, String requestType, String filingType, String academicYear, String role,
            String eventType, LocalDate eventFrom, LocalDate eventTo) {
        if (page < 0 || size < 1 || size > 100 || (search != null && search.length() > 100)
                || (from != null && to != null && from.isAfter(to))
                || (eventFrom != null && eventTo != null && eventFrom.isAfter(eventTo))
                || (status != null && !status.isBlank() && !List.of("PENDING", "APPROVED", "REJECTED").contains(status)))
            throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid request filter.");
        var answers = new LinkedHashMap<String, String>();
        var candidates = Map.of("requestType", requestType == null ? "" : requestType,
                "filingType", filingType == null ? "" : filingType,
                "academicYear", academicYear == null ? "" : academicYear,
                "role", role == null ? "" : role,
                "eventType", eventType == null ? "" : eventType);
        candidates.forEach((key, value) -> { if (!value.isBlank()) {
            if (value.length() > 100) throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid request filter.");
            answers.put(key, value);
        }});
        return new ServiceRequestRepository.Filter(status, search, from, to, answers, eventFrom, eventTo);
    }
}
