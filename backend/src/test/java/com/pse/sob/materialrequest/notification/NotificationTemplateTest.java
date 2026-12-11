package com.pse.sob.materialrequest.notification;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class NotificationTemplateTest {
    @Test
    void delayedEmailIncludesReasonMaterialsAndOptionalDateWithoutStock() {
        var items = List.of(new NotificationTemplate.Item("Pens", "piece", 15),
                new NotificationTemplate.Item("Paper", "ream", 2));
        var template = NotificationTemplate.delayed(7, "Teacher One", items,
                "Waiting for delivery", LocalDate.of(2027, 1, 10));

        assertThat(template.subject()).isEqualTo("Your Material Request Has Been Delayed — Request #7");
        assertThat(template.body()).contains("Dear Teacher One", "- Pens: 15 piece", "- Paper: 2 ream",
                "Waiting for delivery", "Expected availability: 2027-01-10", "School of Business Administration")
                .doesNotContain("stock", "10 pens");
        assertThat(NotificationTemplate.delayed(7, "Teacher One", items, "Waiting", null).body())
                .doesNotContain("Expected availability:");
    }
}
