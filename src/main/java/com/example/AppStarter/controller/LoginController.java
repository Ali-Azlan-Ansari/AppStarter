package com.example.AppStarter.controller;

import com.example.AppStarter.dto.ChangePasswordRequest;
import com.example.AppStarter.dto.GenerateOtpRequest;
import com.example.AppStarter.dto.GenerateOtpResponse;
import com.example.AppStarter.dto.JwtRequest;
import com.example.AppStarter.dto.JwtResponse;
import com.example.AppStarter.dto.VerifyOtpRequest;
import com.example.AppStarter.dto.VerifyOtpResponse;
import com.example.AppStarter.service.LoginService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Validated
public class LoginController {

    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(@Valid @RequestBody JwtRequest request) {
        JwtResponse response = loginService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/generate-otp")
    public ResponseEntity<GenerateOtpResponse> generateOtp(@Valid @RequestBody GenerateOtpRequest request) {
        GenerateOtpResponse response = loginService.generateOtp(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<VerifyOtpResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        VerifyOtpResponse response = loginService.verifyOtp(request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/change-password")
    public ResponseEntity<String> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        String message = loginService.changePassword(request);
        return ResponseEntity.ok(message);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<String> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ex.getMessage());
    }
}