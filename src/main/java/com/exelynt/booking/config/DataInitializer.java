package com.exelynt.booking.config;

import com.exelynt.booking.entity.Resource;
import com.exelynt.booking.entity.Role;
import com.exelynt.booking.entity.User;
import com.exelynt.booking.repository.ResourceRepository;
import com.exelynt.booking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seeds the database with initial users and sample resources on startup.
 * Uses existence checks to prevent duplicate inserts on restart.
 *
 * Seed credentials (DEVELOPMENT/TEST ONLY — do not use in production):
 *   ADMIN: username=admin, password=admin123
 *   USER:  username=user,  password=user123
 *
 * Passwords are stored BCrypt-hashed — never plain text.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner seedData() {
        return args -> {
            seedUsers();
            seedResources();
        };
    }

    private void seedUsers() {
        if (!userRepository.existsByUsername("admin")) {
            User admin = User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .build();
            userRepository.save(admin);
            log.info("Seeded ADMIN user: admin");
        }

        if (!userRepository.existsByUsername("user")) {
            User user = User.builder()
                    .username("user")
                    .password(passwordEncoder.encode("user123"))
                    .role(Role.USER)
                    .build();
            userRepository.save(user);
            log.info("Seeded USER user: user");
        }
    }

    private void seedResources() {
        if (resourceRepository.count() == 0) {
            resourceRepository.save(Resource.builder()
                    .name("Conference Room A")
                    .description("Large conference room with projector, capacity 20 people")
                    .available(true)
                    .build());

            resourceRepository.save(Resource.builder()
                    .name("Conference Room B")
                    .description("Small meeting room, capacity 8 people")
                    .available(true)
                    .build());

            resourceRepository.save(Resource.builder()
                    .name("Company Vehicle - Toyota HiLux")
                    .description("4x4 pickup truck, seats 5, full tank")
                    .available(true)
                    .build());

            resourceRepository.save(Resource.builder()
                    .name("Projector - Epson EB-X41")
                    .description("Portable projector with HDMI/VGA inputs")
                    .available(true)
                    .build());

            resourceRepository.save(Resource.builder()
                    .name("Training Lab - Room 101")
                    .description("Computer lab with 30 workstations, available for full-day booking")
                    .available(true)
                    .build());

            log.info("Seeded 5 sample resources");
        }
    }
}
