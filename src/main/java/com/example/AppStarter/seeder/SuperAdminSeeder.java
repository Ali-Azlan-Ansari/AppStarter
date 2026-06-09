package com.example.AppStarter.seeder;

import com.example.AppStarter.entity.Role;
import com.example.AppStarter.entity.User;
import com.example.AppStarter.repo.RoleRepo;
import com.example.AppStarter.repo.UserRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Order(2)
@Component
public class SuperAdminSeeder implements CommandLineRunner {

    private final UserRepo userRepository;
    private final RoleRepo roleRepo;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.admin.firstName}")
    private String adminFirstName;

    @Value("${app.admin.lastName}")
    private String adminLastName;

    @Value("${app.admin.mobileNo}")
    private String adminMobileNo;

    public SuperAdminSeeder(UserRepo userRepository,
                            RoleRepo roleRepo,
                            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepo = roleRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String email = this.adminEmail;

        if (!userRepository.existsByEmailId(email)) {
            Role superAdminRole = roleRepo.findByRole("SUPER_ADMIN")
                    .orElseThrow(() -> new RuntimeException("SUPER_ADMIN role not found. Ensure RoleSeeder ran first."));

            User admin = new User();
            admin.setEmailId(adminEmail);
            admin.setFirstName(adminFirstName);
            admin.setLastName(adminLastName);
            admin.setMobileNo(adminMobileNo);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setIsEnabled(true);
            admin.setRoles(Set.of(superAdminRole));

            userRepository.save(admin);

            System.out.println("Super Admin seeded.");
        }
    }
}