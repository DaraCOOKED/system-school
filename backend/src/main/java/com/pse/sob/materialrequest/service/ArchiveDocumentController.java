package com.pse.sob.materialrequest.service;

import java.util.List;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/archive")
class ArchiveDocumentController {
    record Movement(long requestId, String documentReference, boolean confirmDisposal) {}
    private final ArchiveDocumentService service;
    ArchiveDocumentController(ArchiveDocumentService service) { this.service = service; }

    @GetMapping("/documents")
    List<Map<String, Object>> documents(@RequestParam(required = false) String search,
            @RequestParam(required = false) String state, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.documents(search, state, page, size);
    }

    @GetMapping("/movements")
    List<Map<String, Object>> history(@RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.history(search, from, to, page, size);
    }

    @PostMapping("/movements")
    Map<String, String> execute(@RequestBody Movement input, Authentication authentication) {
        return Map.of("documentReference", service.execute(input.requestId(), input.documentReference(),
                input.confirmDisposal(), authentication.getName()));
    }
}
