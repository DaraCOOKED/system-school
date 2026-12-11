package com.pse.sob.materialrequest.request;

import java.time.Instant;
import java.time.ZoneId;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pse.sob.materialrequest.common.BusinessException;
import com.pse.sob.materialrequest.notification.DecisionEvent;
import org.springframework.context.ApplicationEventPublisher;

@Service
class RequestService {
    private static final ZoneId PHNOM_PENH = ZoneId.of("Asia/Phnom_Penh");
    private final RequestRepository requests;
    private final ApplicationEventPublisher events;

    RequestService(RequestRepository requests, ApplicationEventPublisher events) {
        this.requests = requests;
        this.events = events;
    }

    record Created(long id, String reference) {}

    @Transactional
    Created submit(RequestInput input, String email) {
        String section = departmentName(input);
        var ids = new HashSet<Long>();
        for (var item : input.items()) {
            if (!ids.add(item.materialId()) || item.quantity() == null || item.quantity() < 1) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid or duplicate material line.");
            }
        }
        long requesterId = requests.requesterId(email);
        var ordered = input.items().stream()
                .sorted(java.util.Comparator.comparing(RequestInput.Item::materialId)).toList();
        var materials = new java.util.LinkedHashMap<Long, RequestRepository.MaterialRow>();
        for (var item : ordered) {
            var material = requests.lockMaterial(item.materialId());
            if (!material.active()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "A material is inactive.");
            }
            if (material.stock() < item.quantity()) {
                throw new BusinessException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Requested quantity exceeds stock.");
            }
            materials.put(item.materialId(), material);
        }
        long id = requests.insert(requesterId, input, section);
        for (var item : ordered) requests.insertItem(id, materials.get(item.materialId()), item.quantity());
        return new Created(id, reference(id, Instant.now()));
    }

    private String departmentName(RequestInput input) {
        if (input.department().equals("School of Business (SoB)")) return input.department();
        if (input.department().equals("Foundation Studies (FS)")) return input.department();
        if (input.department().equals("Other") && input.otherDepartment() != null
                && !input.otherDepartment().isBlank()) return input.otherDepartment().strip();
        throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Choose a department and specify it when Other is selected.");
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    void approve(long id, String adminEmail, LocalDateTime scheduledPickup) {
        var request = pending(id);
        if (scheduledPickup == null || !scheduledPickup.atZone(PHNOM_PENH).toInstant().isAfter(Instant.now())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Pickup time must be in the future.");
        }
        long adminId = requests.requesterId(adminEmail);
        var items = requests.items(request.id());
        var materials = new java.util.LinkedHashMap<Long, RequestRepository.MaterialRow>();
        for (var item : items) {
            var material = requests.lockMaterial(item.materialId());
            if (material.stock() < item.quantity()) {
                throw new BusinessException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "A material has insufficient stock.");
            }
            materials.put(item.materialId(), material);
        }
        for (var item : items) requests.deduct(materials.get(item.materialId()), item, adminId);
        requests.decide(id, adminId, "APPROVED", null, scheduledPickup.atZone(PHNOM_PENH).toInstant(), Instant.now());
        events.publishEvent(new DecisionEvent(id));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    void reject(long id, String adminEmail, String reason) {
        pending(id);
        String trimmed = reason == null ? "" : reason.strip();
        if (trimmed.length() < 5 || trimmed.length() > 500) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Rejection reason must be 5 to 500 characters.");
        }
        requests.decide(id, requests.requesterId(adminEmail), "REJECTED", trimmed, null, Instant.now());
        events.publishEvent(new DecisionEvent(id));
    }

    private RequestRepository.RequestRow pending(long id) {
        var request = requests.lockRequest(id).orElseThrow(() ->
                new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Request not found."));
        if (!request.status().equals("PENDING")) {
            throw new BusinessException(HttpStatus.CONFLICT, "REQUEST_ALREADY_DECIDED", "Request was already decided.");
        }
        return request;
    }

    static String reference(long id, Instant at) {
        return "MR-%d-%04d".formatted(at.atZone(PHNOM_PENH).getYear(), id);
    }
}
