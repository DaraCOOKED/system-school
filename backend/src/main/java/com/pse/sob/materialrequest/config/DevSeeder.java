package com.pse.sob.materialrequest.config;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
@Profile("dev & !prod & !test")
class DevSeeder implements ApplicationRunner {

    private static final Map<String, Integer> INITIAL_STOCK = Map.of(
            "A4 copy paper", 30,
            "Whiteboard marker", 3);

    private final DevSeedRepository seeds;
    private final PasswordEncoder encoder;
    private final String password;

    DevSeeder(DevSeedRepository seeds, PasswordEncoder encoder,
              @Value("${app.seed.password}") String password) {
        this.seeds = seeds;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        long adminId = seeds.lockAdmin();
        if (!password.isBlank()) {
            if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException("DEV_SEED_PASSWORD exceeds BCrypt's 72-byte limit.");
            }
            createTeacher("Demo Teacher One", "teacher.one@example.test");
            createTeacher("Demo Teacher Two", "teacher.two@example.test");
        }

        for (var material : seeds.lockUnstockedSampleMaterials()) {
            seeds.addInitialStock(material.id(), INITIAL_STOCK.get(material.name()), adminId);
        }
    }

    private void createTeacher(String name, String email) {
        if (!seeds.teacherExists(email)) {
            seeds.insertTeacher(name, email, encoder.encode(password));
        }
    }
}
