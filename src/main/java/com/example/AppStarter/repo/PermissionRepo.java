package com.example.AppStarter.repo;

import com.example.AppStarter.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepo extends JpaRepository<Permission,Integer> {
}
