package com.example.AppStarter.controller;

import com.example.AppStarter.dto.RequestUser;
import com.example.AppStarter.dto.ResponceUser;
import com.example.AppStarter.dto.Roles;
import com.example.AppStarter.entity.User;
import com.example.AppStarter.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UserController {
    @Autowired
    private UserService userService;

    @PostMapping("/user-customer")
    public ResponseEntity<ResponceUser> registerCustomer (@RequestBody RequestUser user){
        return ResponseEntity.ok(userService.registerUser(user, Roles.CUSTOMER.name()));
    }
    @PostMapping("/user-admin")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ResponseEntity<ResponceUser> registerAdmin (@RequestBody RequestUser user){
        return ResponseEntity.ok(userService.registerUser(user, Roles.ADMIN.name()));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','ADMIN')")
    public ResponseEntity<List<ResponceUser>> getAllUser(){
        return  ResponseEntity.ok(userService.AllUsers());
    }
}
