package com.example.AppStarter.seeder;

import com.example.AppStarter.dto.Roles;
import com.example.AppStarter.entity.Role;
import com.example.AppStarter.repo.RoleRepo;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Order(1)
@Component
public class RoleSeeder implements CommandLineRunner {

    private final RoleRepo roleRepo;

    public RoleSeeder(RoleRepo roleRepo) {
        this.roleRepo = roleRepo;
    }

    @Override
    public void run(String... args) {
        List<String> roleNames = Arrays.stream(Roles.values())
                .map(Enum::name)
                .toList();

        long seeded = roleNames.stream()
                .filter(roleName -> !roleRepo.existsByRole(roleName))
                .map(roleName -> roleRepo.save(Role.builder().role(roleName).build()))
                .count();

        if (seeded > 0) {
            System.out.println(seeded + " role(s) seeded.");
        } else {
            System.out.println("All roles already exist, skipping.");
        }
    }
}