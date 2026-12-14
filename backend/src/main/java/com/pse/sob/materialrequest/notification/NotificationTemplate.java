package com.pse.sob.materialrequest.notification;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.web.util.HtmlUtils;

record NotificationTemplate(String subject, String body, String html) {
    record Item(String name, String unit, int quantity) {}

    static NotificationTemplate delayed(long id, String requester, List<Item> items,
            String reason, LocalDate expected) {
        String date = expected == null ? "Not specified" : expected.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
        return create(id, requester, items, "Delayed",
                "Your material request has been reviewed. However, we are currently unable to fulfill your request.",
                "Reason for delay:\n" + reason + "\n\nExpected material availability:\n" + date
                + "\n\nPlease note that this date is an estimate. We will notify you again when your request is approved or rejected.",
                "Thank you for your patience and understanding.", "#92400e");
    }

    static NotificationTemplate decided(long id, String requester, List<Item> items,
            String decision, String reason, String pickup) {
        return decided(id, requester, items, decision, reason, pickup, null);
    }

    static NotificationTemplate decided(long id, String requester, List<Item> items,
            String decision, String reason, String pickup, String instructions) {
        boolean approved = decision.equals("APPROVED");
        return create(id, requester, items, approved ? "Approved" : "Rejected",
                approved ? "Your material request has been approved by the School of Business Administration."
                    : "Your material request has been reviewed but could not be approved.",
                approved ? "Pickup information:\nDate and time: " + pickup
                    + " (Asia/Phnom_Penh)\nLocation: School of Business Administration Office"
                    + (instructions == null || instructions.isBlank() ? "" : "\n\nAdditional instructions:\n" + instructions)
                    + "\n\nPlease collect your materials at the scheduled date and time."
                    : "Reason for rejection:\n" + reason
                    + "\n\nPlease contact the School of Business Administration if you require further clarification.",
                approved ? "Thank you." : "Thank you for your understanding.", approved ? "#166534" : "#b91c1c");
    }

    private static NotificationTemplate create(long id, String name, List<Item> items, String status,
            String introduction, String details, String thanks, String color) {
        String materials = items.stream().map(i -> "- %s: %d %s".formatted(i.name(), i.quantity(), i.unit()))
                .collect(java.util.stream.Collectors.joining("\n"));
        String body = "Dear " + name + ",\n\n" + introduction + "\n\nRequest information:\nRequest ID: " + id
                + "\nRequested materials:\n" + materials + "\nStatus: " + status + "\n\n" + details
                + "\n\n" + thanks + "\n\nBest regards,\nSoB Administration\nPSE Institute";
        String rows = items.stream().map(i -> "<tr><td style=\"padding:10px;border-bottom:1px solid #ddd\">"
                + escape(i.name()) + "</td><td style=\"padding:10px;border-bottom:1px solid #ddd\">"
                + i.quantity() + " " + escape(i.unit()) + "</td></tr>").collect(java.util.stream.Collectors.joining());
        String html = "<!doctype html><html lang=\"en\"><head><meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"></head>"
                + "<body style=\"margin:0;background:#f3f6f9;font-family:Arial,'Noto Sans Khmer',sans-serif;color:#183343\">"
                + "<table role=\"presentation\" style=\"width:100%;max-width:600px;margin:auto;background:white;border-collapse:collapse\">"
                + "<tr><td style=\"padding:24px;background:#024a6c;color:white\"><strong>School of Business</strong><br>PSE Institute</td></tr>"
                + "<tr><td style=\"padding:24px;overflow-wrap:anywhere\"><p>Dear " + escape(name) + ",</p><p>" + escape(introduction)
                + "</p><p><strong>Request #" + id + "</strong><br>Status: <strong style=\"color:" + color + "\">" + status
                + "</strong></p><table style=\"width:100%;border-collapse:collapse;text-align:left\"><thead><tr>"
                + "<th style=\"padding:10px;background:#edf5fa\">Requested material</th><th style=\"padding:10px;background:#edf5fa\">Quantity</th>"
                + "</tr></thead><tbody>" + rows + "</tbody></table><p style=\"line-height:1.7\">"
                + escape(details).replace("\n", "<br>") + "</p><p>" + escape(thanks)
                + "</p><p>Best regards,<br>SoB Administration<br>PSE Institute</p></td></tr>"
                + "<tr><td style=\"padding:20px;background:#edf5fa;font-size:12px\">SoB Administration · PSE Institute</td></tr></table></body></html>";
        return new NotificationTemplate("Material Request " + status + " — #" + id, body, html);
    }

    private static String escape(String value) { return HtmlUtils.htmlEscape(value == null ? "" : value, "UTF-8"); }
}
