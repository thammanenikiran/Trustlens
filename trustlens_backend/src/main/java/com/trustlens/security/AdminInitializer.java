package com.trustlens.security;

import com.trustlens.user.entity.Role;
import com.trustlens.user.entity.User;
import com.trustlens.user.entity.UserStatus;
import com.trustlens.user.repository.RoleRepository;
import com.trustlens.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${trustlens.admin.provision-email:}")
    private String adminEmail;

    @Value("${trustlens.admin.provision-password:}")
    private String adminPassword;

    public AdminInitializer(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("No administrative account provision credentials configured via ADMIN_PROVISION_EMAIL/PASSWORD.");
            return;
        }

        String email = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Configured administrator account [{}] already exists in database.", email);
            return;
        }

        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseGet(() ->
                roleRepository.save(new Role("ROLE_ADMIN", "System administrator")));
        Role userRole = roleRepository.findByName("ROLE_USER").orElseGet(() ->
                roleRepository.save(new Role("ROLE_USER", "Standard user")));

        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);
        roles.add(userRole);

        User admin = new User();
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setFirstName("System");
        admin.setLastName("Administrator");
        admin.setStatus(UserStatus.ACTIVE);
        admin.setRoles(roles);

        userRepository.save(admin);
        log.info("Administrator account [{}] successfully provisioned from environment credentials.", email);
    }
}
