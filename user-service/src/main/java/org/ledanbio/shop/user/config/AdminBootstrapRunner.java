package org.ledanbio.shop.user.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.model.enums.ROLE;
import org.ledanbio.shop.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.email:}")
    private String email;

    @Value("${app.bootstrap-admin.password:}")
    private String password;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.countByRole(ROLE.ADMIN) > 0 || email.isBlank() || password.isBlank()) {
            return;
        }
        User user = userRepository.findByEmail(email).orElseGet(() -> User.builder()
                .firstName("System")
                .lastName("Administrator")
                .email(email)
                .password(passwordEncoder.encode(password))
                .role(ROLE.ADMIN)
                .build());
        user.setRole(ROLE.ADMIN);
        userRepository.save(user);
        log.info("Bootstrap administrator configured: {}", email);
    }
}
