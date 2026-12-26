package com.pse.sob.materialrequest.service;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/services")
class ServiceAnalyticsController {
    private final ServiceForms forms;
    private final ServiceAnalyticsRepository repository;

    ServiceAnalyticsController(ServiceForms forms, ServiceAnalyticsRepository repository) {
        this.forms = forms; this.repository = repository;
    }

    @GetMapping("/{code}/analytics")
    Map<String, Object> analytics(@PathVariable String code) {
        forms.get(code);
        return repository.analytics(code);
    }
}
