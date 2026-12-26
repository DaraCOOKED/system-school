package com.pse.sob.materialrequest.service;

import com.pse.sob.materialrequest.common.BusinessException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class ServiceForms {
    public record Field(String key, String label, String type, boolean required,
            List<String> options, String visibleWhenKey, String visibleWhenValue) {}
    public record Section(String title, String description, Boolean optional,
            List<String> showFor, List<Field> fields) {}
    public record Form(String code, String title, String description, List<Section> sections) {}

    private final Map<String, Form> forms;

    public ServiceForms(ObjectMapper json) throws IOException {
        var resource = new ClassPathResource("forms/service-forms.json");
        String source;
        try (var input = resource.getInputStream()) {
            source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        var loaded = json.readValue(source, Form[].class);
        var byCode = new LinkedHashMap<String, Form>();
        for (var form : loaded) byCode.put(form.code(), form);
        this.forms = Map.copyOf(byCode);
    }

    public Form get(String code) {
        var form = forms.get(code);
        if (form == null) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Request service not found.");
        return form;
    }

    public Map<String, Object> clean(Form form, Map<String, Object> submitted, String requesterName) {
        return clean(form, submitted, requesterName, "");
    }

    public Map<String, Object> clean(Form form, Map<String, Object> submitted, String requesterName, String requesterEmail) {
        if (submitted == null) throw invalid("Answers are required.");
        if (submitted.size() > 40) throw invalid("Too many answers.");
        var result = new LinkedHashMap<String, Object>();
        String requestType = submitted.get("requestType") instanceof String value ? value : "";
        for (var section : form.sections()) {
            if (section.showFor() != null && !section.showFor().contains(requestType)) continue;
            for (var field : section.fields()) {
                if (field.visibleWhenKey() != null && !visible(field, submitted)) continue;
                if (field.type().equals("identity")) {
                    result.put(field.key(), requesterName);
                    continue;
                }
                if (field.type().equals("emailIdentity")) {
                    result.put(field.key(), requesterEmail);
                    continue;
                }
                Object raw = submitted.get(field.key());
                if (field.type().equals("checkboxes")) {
                    if (raw == null) {
                        if (field.required()) throw invalid(field.label() + " is required.");
                        continue;
                    }
                    if (!(raw instanceof List<?> values) || values.size() > 10
                            || values.stream().anyMatch(value -> !(value instanceof String)
                                || !field.options().contains(value))) throw invalid("Invalid choice for " + field.label());
                    if (!values.isEmpty()) result.put(field.key(), values);
                    continue;
                }
                if (raw == null || raw.equals("")) {
                    if (field.required()) throw invalid(field.label() + " is required.");
                    continue;
                }
                if (!(raw instanceof String value)) throw invalid("Invalid value for " + field.label());
                value = value.strip();
                if (value.isEmpty()) {
                    if (field.required()) throw invalid(field.label() + " is required.");
                    continue;
                }
                if (value.length() > 10000) throw invalid(field.label() + " is too long.");
                switch (field.type()) {
                    case "select", "radio" -> {
                        if (field.options() == null || !field.options().contains(value))
                            throw invalid("Invalid choice for " + field.label());
                    }
                    case "number" -> {
                        try {
                            long number = Long.parseLong(value);
                            long minimum = field.key().equals("oneSidedPapers") || field.key().equals("twoSidedPapers") ? 0 : 1;
                            if (number < minimum || number > 1_000_000) throw invalid("Invalid number for " + field.label());
                        } catch (NumberFormatException failure) { throw invalid("Invalid number for " + field.label()); }
                    }
                    case "date" -> { try { LocalDate.parse(value); } catch (RuntimeException failure) { throw invalid("Invalid date for " + field.label()); } }
                    case "time" -> { try { LocalTime.parse(value); } catch (RuntimeException failure) { throw invalid("Invalid time for " + field.label()); } }
                    case "datetime-local" -> { try { LocalDateTime.parse(value); } catch (RuntimeException failure) { throw invalid("Invalid date and time for " + field.label()); } }
                    case "text", "textarea" -> { }
                    default -> throw new IllegalStateException("Unknown form field type: " + field.type());
                }
                result.put(field.key(), value);
            }
        }
        for (var key : submitted.keySet()) {
            if (!result.containsKey(key) && submitted.get(key) != null && !submitted.get(key).equals("")
                    && !submitted.get(key).equals(List.of()) && !List.of("requesterName", "requesterEmail").contains(key)) {
                throw invalid("Answer does not apply to this request: " + key);
            }
        }
        return result;
    }

    private boolean visible(Field field, Map<String, Object> answers) {
        Object control = answers.get(field.visibleWhenKey());
        return field.visibleWhenValue().equals(control)
                || control instanceof List<?> values && values.contains(field.visibleWhenValue());
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
