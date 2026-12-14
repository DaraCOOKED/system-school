package com.pse.sob.materialrequest.notification;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.web.util.HtmlUtils;

record NotificationTemplate(String subject, String body, String html) {
    record Item(String name, String unit, int quantity) {}
    private static final ZoneId PHNOM_PENH = ZoneId.of("Asia/Phnom_Penh");
    private static final String FOOTER = "School of Business Administration\nPSE Institute\n\n"
            + "This is an automatically generated notification from the SoB Request Management System.";

    String htmlWithoutInlineLogo() {
        return html.replaceAll("<img src=\"cid:pse-logo\"[^>]*>", "PSE Institute");
    }

    static NotificationTemplate delayed(long id, String requester, List<Item> items,
            String reason, LocalDate expected) {
        if (expected == null) throw new IllegalStateException("Delayed notification has no availability date.");
        String date = expected.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
        return create(id, requester, items, "Delayed", "#92400e", "#fff7ed",
                "Your material request has been reviewed. We are currently unable to fulfill it.",
                "Reason for delay:\n" + required(reason, "delay reason") + "\n\nExpected material availability: " + date
                + "\n\nThis date is an estimate. You will receive another notification when your request is updated.",
                "Thank you for your patience and understanding.");
    }

    static NotificationTemplate decided(long id, String requester, List<Item> items,
            String decision, String reason, Instant pickup, String instructions) {
        if (decision.equals("APPROVED")) {
            if (pickup == null) throw new IllegalStateException("Approved notification has no pickup date and time.");
            var local = pickup.atZone(PHNOM_PENH);
            String date = local.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
            String time = local.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
            return create(id, requester, items, "Approved", "#166534", "#f0fdf4",
                    "Your material request has been approved by the School of Business Administration.",
                    "Pickup date: " + date + "\nPickup time: " + time + " (Asia/Phnom_Penh)"
                    + "\nPickup location: School of Business Administration Office"
                    + (instructions == null || instructions.isBlank() ? "" : "\n\nAdditional instructions:\n" + instructions)
                    + "\n\nPlease collect your materials at the scheduled date and time.",
                    "Thank you.");
        }
        if (!decision.equals("REJECTED")) throw new IllegalArgumentException("Unknown decision type.");
        return create(id, requester, items, "Rejected", "#b91c1c", "#fef2f2",
                "Your material request has been reviewed but could not be approved.",
                "Reason for rejection:\n" + required(reason, "rejection reason")
                + "\n\nPlease contact the School of Business Administration if you require further clarification.",
                "Thank you for your understanding.");
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalStateException("Notification has no " + label + ".");
        return value;
    }

    private static NotificationTemplate create(long id, String name, List<Item> items, String status,
            String color, String statusBackground, String introduction, String details, String thanks) {
        String materials = items.stream().map(i -> "- %s: %d %s".formatted(i.name(), i.quantity(), i.unit()))
                .collect(java.util.stream.Collectors.joining("\n"));
        String body = "Dear " + name + ",\n\n" + introduction + "\n\nRequest ID: " + id
                + "\nStatus: " + status + "\n\nRequested materials:\n" + materials + "\n\n" + details
                + "\n\n" + thanks + "\n\n" + FOOTER;
        String rows = items.stream().map(i -> "<tr><td style=\"padding:12px;border-bottom:1px solid #e2e8f0\">"
                + escape(i.name()) + "</td><td align=\"right\" style=\"padding:12px;border-bottom:1px solid #e2e8f0;white-space:nowrap\">"
                + i.quantity() + " " + escape(i.unit()) + "</td></tr>")
                .collect(java.util.stream.Collectors.joining());
        String html = "<!doctype html><html lang=\"en\"><head><meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"></head>"
                + "<body style=\"margin:0;padding:16px 8px;background:#f3f6f9;font-family:Arial,sans-serif;color:#183343\">"
                + "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"width:100%;max-width:600px;margin:auto;background:#ffffff;border-collapse:collapse\">"
                + "<tr><td bgcolor=\"#024a6c\" style=\"padding:20px 16px;background:#024a6c;color:#ffffff\">"
                + "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"width:100%\"><tr>"
                + "<td width=\"136\" valign=\"middle\"><span style=\"display:inline-block;background:#ffffff;padding:6px\">"
                + "<img src=\"cid:pse-logo\" alt=\"PSE Institute logo\" width=\"120\" height=\"48\" style=\"display:block;width:120px;max-width:100%;height:auto;border:0\"></span></td>"
                + "<td valign=\"middle\" style=\"padding-left:10px;color:#ffffff\"><strong style=\"font-size:18px;line-height:1.3\">School of Business</strong>"
                + "<br><span style=\"font-size:13px;line-height:1.5\">PSE Institute</span></td></tr></table></td></tr>"
                + "<tr><td style=\"padding:28px 24px;overflow-wrap:anywhere\"><p style=\"margin:0 0 18px\">Dear " + escape(name) + ",</p>"
                + "<p style=\"margin:0 0 20px;line-height:1.6\">" + escape(introduction) + "</p>"
                + "<p style=\"margin:0 0 16px\"><strong>Request ID: " + id + "</strong><br>"
                + "<span style=\"display:inline-block;margin-top:8px;padding:6px 10px;color:" + color + ";background:" + statusBackground
                + ";font-weight:bold\">" + status + "</span></p>"
                + "<table style=\"width:100%;border-collapse:collapse;text-align:left;font-size:14px\"><thead><tr>"
                + "<th style=\"padding:12px;background:#edf5fa\">Requested material</th>"
                + "<th align=\"right\" style=\"padding:12px;background:#edf5fa\">Quantity</th></tr></thead><tbody>"
                + rows + "</tbody></table>"
                + "<p style=\"margin:22px 0;line-height:1.7\">" + escape(details).replace("\n", "<br>") + "</p>"
                + "<p style=\"margin:0;line-height:1.6\">" + escape(thanks) + "</p></td></tr>"
                + "<tr><td bgcolor=\"#edf5fa\" style=\"padding:20px 24px;background:#edf5fa;color:#355569;font-size:12px;line-height:1.6\">"
                + escape(FOOTER).replace("\n", "<br>") + "</td></tr></table></body></html>";
        return new NotificationTemplate("Material Request " + status, body, html);
    }

    private static String escape(String value) { return HtmlUtils.htmlEscape(value == null ? "" : value, "UTF-8"); }
}
