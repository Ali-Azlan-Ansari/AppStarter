package com.example.AppStarter.Repo;

import com.example.AppStarter.Entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepo extends JpaRepository<Role,Integer> {

     Optional<Role> findByRole(String role);
}
