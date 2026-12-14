package com.pse.sob.materialrequest.notification;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class NotificationTemplateTest {
    final List<NotificationTemplate.Item> items = List.of(new NotificationTemplate.Item("Pens <script>", "piece", 15),
            new NotificationTemplate.Item("Paper ក្រដាស", "ream", 2));

    @Test void delayedIncludesActualReasonEstimateAndAllMaterials() {
        var t = NotificationTemplate.delayed(7, "Teacher មួយ", items, "Waiting <b>for delivery</b>", LocalDate.of(2027, 1, 10));
        assertThat(t.subject()).isEqualTo("Material Request Delayed — #7");
        assertThat(t.body()).contains("Waiting <b>for delivery</b>", "10 January 2027", "estimate", "15 piece", "2 ream");
        assertThat(t.html()).contains("&lt;script&gt;", "&lt;b&gt;", "ក្រដាស", "viewport", "width:100%")
                .doesNotContain("<script>", "<b>for delivery", "stock_quantity");
    }

    @Test void approvalAndRejectionContainDecisionDetailsWithoutStock() {
        var approved = NotificationTemplate.decided(7, "<img>", items, "APPROVED", null, "18 December 2026 at 9:30 AM", "Use <side> door");
        assertThat(approved.body()).contains("18 December 2026 at 9:30 AM", "Asia/Phnom_Penh", "Administration Office", "Use <side> door");
        assertThat(approved.html()).contains("&lt;img&gt;", "&lt;side&gt;", "#166534").doesNotContain("<img>");
        var rejected = NotificationTemplate.decided(7, "Teacher", items, "REJECTED", "Budget unavailable", null);
        assertThat(rejected.body()).contains("Budget unavailable", "further clarification").doesNotContain("Pickup", "stock");
        assertThat(rejected.html()).contains("#b91c1c");
    }
}
