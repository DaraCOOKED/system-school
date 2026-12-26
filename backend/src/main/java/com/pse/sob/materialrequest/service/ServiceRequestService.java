package com.pse.sob.materialrequest.service;

import com.pse.sob.materialrequest.common.BusinessException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class ServiceRequestService {
    public record Created(long id, String reference) {}

    private final ServiceForms forms;
    private final ServiceRequestRepository repository;
    private final ObjectMapper json;
    private final ApplicationEventPublisher events;

    ServiceRequestService(ServiceForms forms, ServiceRequestRepository repository,
            ObjectMapper json, ApplicationEventPublisher events) {
        this.forms = forms; this.repository = repository; this.json = json; this.events = events;
    }

    @Transactional
    public Created submit(String code, Map<String, Object> input, String email) {
        var form = forms.get(code);
        var requester = repository.requester(email);
        var answers = forms.clean(form, input, requester.name(), requester.email());
        String summary = switch (code) {
            case "event-support" -> (String) answers.get("eventType");
            case "archived-files" -> (String) answers.get("requestType") + " · "
                    + answers.getOrDefault("fileTitle", answers.getOrDefault("referenceNumber", ""));
            case "copying" -> (String) answers.get("documentType");
            default -> throw new IllegalStateException("Unknown service.");
        };
        long id = repository.create(code, requester, summary.substring(0, Math.min(255, summary.length())),
                json.writeValueAsString(answers));
        return new Created(id, reference(code, id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> detail(String code, long id) {
        forms.get(code);
        var result = new LinkedHashMap<String, Object>(repository.detail(code, id));
        result.put("answers", json.readValue((String) result.get("answers"), Map.class));
        result.put("history", repository.history(id));
        result.put("notifications", repository.notifications(id));
        return result;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void decide(String code, long id, String status, String reason, String adminEmail) {
        forms.get(code);
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) throw invalid("Invalid decision.");
        String trimmed = reason == null ? "" : reason.strip();
        if (status.equals("REJECTED") && (trimmed.length() < 5 || trimmed.length() > 500))
            throw invalid("Enter a rejection reason between 5 and 500 characters.");
        if (status.equals("APPROVED") && trimmed.length() > 500) throw invalid("Response is too long.");
        var locked = repository.lock(code, id);
        if (!"PENDING".equals(locked.get("status")))
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_DECIDED", "This request has already been decided.");
        var admin = repository.requester(adminEmail);
        repository.decide(id, status, trimmed.isEmpty() ? null : trimmed, admin.id());
        events.publishEvent(new ServiceDecisionEvent(id));
    }

    public static String reference(String code, long id) {
        String prefix = switch (code) {
            case "event-support" -> "ES";
            case "archived-files" -> "AF";
            case "copying" -> "CP";
            default -> throw new IllegalArgumentException("Unknown service.");
        };
        return prefix + "-" + String.format("%04d", id);
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
