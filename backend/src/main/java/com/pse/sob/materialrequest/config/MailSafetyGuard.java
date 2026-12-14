package com.pse.sob.materialrequest.config;

import com.pse.sob.materialrequest.notification.EmailSettings;
import org.springframework.stereotype.Component;

/** EmailSettings validates configuration at startup, including the development recipient guard. */
@Component
class MailSafetyGuard {
    MailSafetyGuard(EmailSettings settings) {}
}
