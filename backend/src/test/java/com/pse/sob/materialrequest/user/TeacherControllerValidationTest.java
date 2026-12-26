package com.pse.sob.materialrequest.user;

import static org.assertj.core.api.Assertions.assertThat;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class TeacherControllerValidationTest {
    @Test void nameAndGmailAddressAreValidWithoutManualPassword() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var input = new TeacherController.NewTeacher("somnangdara", "dara.somnang020@gmail.com");
            assertThat(factory.getValidator().validate(input)).isEmpty();
        }
    }
}
