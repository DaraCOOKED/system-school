package com.pse.sob.materialrequest.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.time.LocalDate;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class RequestController {
    private final RequestService service;
    private final RequestRepository repository;

    RequestController(RequestService service, RequestRepository repository) {
        this.service = service;
        this.repository = repository;
    }

    record Rejection(@NotBlank String reason) {}
    record Approval(@NotNull LocalDateTime pickupAt, @Size(max = 2000) String instructions) {}
    record Delay(@NotBlank @Size(min = 5, max = 500) String reason, @NotNull LocalDate expectedAvailability) {}

    @GetMapping("/admin/material-requests")
    java.util.List<java.util.Map<String, Object>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100 || (search != null && search.length() > 100)
                || (from != null && to != null && from.isAfter(to))) {
            throw new com.pse.sob.materialrequest.common.BusinessException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid page or size.");
        }
        return repository.list(status, search, from, to, page, size);
    }

    @GetMapping("/admin/material-requests/{id}")
    java.util.Map<String, Object> detail(@PathVariable long id) {
        return repository.detail(id);
    }

    @PostMapping("/material-requests")
    RequestService.Created submit(@Valid @RequestBody RequestInput input, Authentication authentication) {
        return service.submit(input, authentication.getName());
    }

    @PostMapping("/admin/material-requests/{id}/approve")
    void approve(@PathVariable long id, @Valid @RequestBody Approval input, Authentication authentication) {
        service.approve(id, authentication.getName(), input.pickupAt(), input.instructions());
    }

    @PostMapping("/admin/material-requests/{id}/delay")
    void delay(@PathVariable long id, @Valid @RequestBody Delay input, Authentication authentication) {
        service.delay(id, authentication.getName(), input.reason(), input.expectedAvailability());
    }

    @PostMapping("/admin/material-requests/{id}/reject")
    void reject(@PathVariable long id, @Valid @RequestBody Rejection input, Authentication authentication) {
        service.reject(id, authentication.getName(), input.reason());
    }
}
