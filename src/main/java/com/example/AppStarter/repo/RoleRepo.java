package com.example.AppStarter.repo;

import com.example.AppStarter.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepo extends JpaRepository<Role,Integer> {

     Optional<Role> findByRole(String role);
     boolean existsByRole(String emailId);
}
