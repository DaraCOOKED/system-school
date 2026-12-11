package com.pse.sob.materialrequest.notification;

import java.time.LocalDate;
import java.util.List;

record NotificationTemplate(String subject, String body) {
    record Item(String name, String unit, int quantity) {}

    static NotificationTemplate delayed(long id, String requester, List<Item> items,
            String reason, LocalDate expectedAvailability) {
        String materials = items.stream()
                .map(item -> "- %s: %d %s".formatted(item.name(), item.quantity(), item.unit()))
                .reduce((left, right) -> left + "\n" + right).orElse("- No materials listed");
        String expected = expectedAvailability == null ? "" : "Expected availability: " + expectedAvailability + "\n\n";
        return new NotificationTemplate("Your Material Request Has Been Delayed — Request #" + id,
                "Dear " + requester + ",\n\n"
                + "Your material request has been reviewed. Unfortunately, we are currently unable to fulfill your request.\n\n"
                + "Request ID: " + id + "\nStatus: Delayed\nRequested materials:\n" + materials + "\n\n"
                + "Message from SoB Administration:\n" + reason + "\n\n"
                + expected
                + "We will notify you when your request can be fulfilled.\n\n"
                + "Thank you for your patience and understanding.\n\n"
                + "Best regards,\nSchool of Business Administration\nPSE Institute");
    }

    static NotificationTemplate decided(long id, String requester, List<Item> items,
            String decision, String reason, String pickup) {
        String materials = items.stream()
                .map(item -> "- %s: %d %s".formatted(item.name(), item.quantity(), item.unit()))
                .reduce((left, right) -> left + "\n" + right).orElse("- No materials listed");
        String detail = "APPROVED".equals(decision)
                ? "Pickup date and time: " + pickup + " (Asia/Phnom_Penh)"
                : "Reason: " + reason;
        return new NotificationTemplate("Your Material Request Has Been "
                + ("APPROVED".equals(decision) ? "Approved" : "Rejected") + " — Request #" + id,
                "Dear " + requester + ",\n\nYour material request has been "
                + decision.toLowerCase(java.util.Locale.ROOT) + ".\n\nRequest ID: " + id
                + "\nRequested materials:\n" + materials + "\n\n" + detail
                + "\n\nBest regards,\nSchool of Business Administration\nPSE Institute");
    }
}
