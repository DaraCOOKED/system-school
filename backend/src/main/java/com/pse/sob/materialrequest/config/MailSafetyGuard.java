package com.pse.sob.materialrequest.config;

import com.pse.sob.materialrequest.notification.EmailSettings;
import org.springframework.stereotype.Component;

/** EmailSettings validates the selected provider and recipient policy at startup. */
@Component
class MailSafetyGuard {
    MailSafetyGuard(EmailSettings settings) {}
}
