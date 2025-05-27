package com.example.AppStarter.Controller;

import com.example.AppStarter.Components.JwtHelper;
import com.example.AppStarter.DTO.JwtRequest;
import com.example.AppStarter.DTO.JwtResponse;
import com.example.AppStarter.DTO.Roles;
import com.example.AppStarter.Entity.User;
import com.example.AppStarter.Service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UserController {
    @Autowired
    private UserService userService;

    @PostMapping("/user-customer")
    public ResponseEntity<User> registerCustomer (@RequestBody User user){
        return ResponseEntity.ok(userService.registerCustomer(user));
    }
    @PostMapping("/user-admin")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ResponseEntity<User> registerAdmin (@RequestBody User user){
        return ResponseEntity.ok(userService.registerAdmin(user));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','ADMIN')")
    public ResponseEntity<List<User>> getAllUser(){
        return  ResponseEntity.ok(userService.AllUsers());
    }
}
