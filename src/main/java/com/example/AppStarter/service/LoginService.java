package com.example.AppStarter.service;

import com.example.AppStarter.components.JwtHelper;
import com.example.AppStarter.dto.GenerateOtpRequest;
import com.example.AppStarter.dto.GenerateOtpResponse;
import com.example.AppStarter.dto.JwtRequest;
import com.example.AppStarter.dto.JwtResponse;
import com.example.AppStarter.dto.VerifyOtpRequest;
import com.example.AppStarter.dto.VerifyOtpResponse;
import com.example.AppStarter.dto.ChangePasswordRequest;
import com.example.AppStarter.entity.User;
import com.example.AppStarter.exception.BadRequestException;
import com.example.AppStarter.exception.ResourceNotFoundException;
import com.example.AppStarter.repo.UserRepo;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Optional;

@Service
@Transactional
public class LoginService {

    private static final Logger logger = LoggerFactory.getLogger(LoginService.class);
    private static final int OTP_LENGTH = 6;
    private static final int MAX_OTP_ATTEMPTS = 3;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserDetailsService userDetailsService;
    private final AuthenticationManager authenticationManager;
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final OtpStorageService otpStorageService;
    private final JavaMailSender mailSender;
    private final JwtHelper jwtHelper;

    @Value("${app.email.from:noreply@appstarter.com}")
    private String fromEmail;

    @Value("${app.otp.ttl-minutes:5}")
    private int otpTtlMinutes;

    public LoginService(UserDetailsService userDetailsService,
                        AuthenticationManager authenticationManager,
                        UserRepo userRepo,
                        PasswordEncoder passwordEncoder,
                        OtpStorageService otpStorageService,
                        JavaMailSender mailSender,
                        JwtHelper jwtHelper) {
        this.userDetailsService = userDetailsService;
        this.authenticationManager = authenticationManager;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.otpStorageService = otpStorageService;
        this.mailSender = mailSender;
        this.jwtHelper = jwtHelper;
    }

    public JwtResponse login(JwtRequest request) {
        logger.debug("Attempting login for email: {}", request.getEmail());

        authenticate(request.getEmail(), request.getPassword());

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        String token = jwtHelper.generateToken(userDetails);

        logger.info("User logged in successfully: {}", request.getEmail());
        return JwtResponse.builder()
                .jwtToken(token)
                .username(userDetails.getUsername())
                .build();
    }

    public GenerateOtpResponse generateOtp(GenerateOtpRequest request) {
        String email = request.getEmail().toLowerCase().trim();
        logger.debug("Generating OTP for email: {}", email);

        User user = userRepo.findByEmailId(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        if (!user.isEnabled()) {
            throw new BadRequestException("Account is disabled. Please contact administrator.");
        }

        long attempts = otpStorageService.getOtpAttempts(email);
        if (attempts >= 5) {
            throw new BadRequestException("Too many OTP requests. Please try again later.");
        }

        String otp = generateSecureOtp();
        otpStorageService.storeOtp(email, otp);
        otpStorageService.incrementOtpAttempts(email);

        sendOtpEmail(email, otp);

        logger.info("OTP generated and sent for email: {}", email);
        return GenerateOtpResponse.builder()
                .message("OTP sent successfully to your email")
                .expiresInMinutes(otpTtlMinutes)
                .build();
    }

    public VerifyOtpResponse verifyOtp(VerifyOtpRequest request) {
        String email = request.getEmail().toLowerCase().trim();
        String providedOtp = request.getOtp().trim();
        logger.debug("Verifying OTP for email: {}", email);

        if (providedOtp.length() != OTP_LENGTH || !providedOtp.matches("\\d+")) {
            throw new BadRequestException("Invalid OTP format. OTP must be 6 digits.");
        }

        Optional<String> storedOtpOpt = otpStorageService.getOtp(email);
        if (storedOtpOpt.isEmpty()) {
            throw new BadRequestException("OTP expired or not found. Please request a new one.");
        }

        String storedOtp = storedOtpOpt.get();

        if (!storedOtp.equals(providedOtp)) {
            otpStorageService.incrementOtpAttempts(email);
            long attempts = otpStorageService.getOtpAttempts(email);
            if (attempts >= MAX_OTP_ATTEMPTS) {
                otpStorageService.deleteOtp(email);
                otpStorageService.resetOtpAttempts(email);
                throw new BadRequestException("Maximum OTP verification attempts exceeded. Please request a new OTP.");
            }
            throw new BadRequestException("Invalid OTP. Attempts remaining: " + (MAX_OTP_ATTEMPTS - attempts));
        }

        otpStorageService.storeOtpVerified(email);
        otpStorageService.deleteOtp(email);
        otpStorageService.resetOtpAttempts(email);

        logger.info("OTP verified successfully for email: {}", email);
        return VerifyOtpResponse.builder()
                .message("OTP verified successfully")
                .verified(true)
                .build();
    }

    public String changePassword(ChangePasswordRequest request) {
        String email = request.getEmail().toLowerCase().trim();
        String newPassword = request.getNewPassword();
        logger.debug("Changing password for email: {}", email);

        if (!otpStorageService.isOtpVerified(email)) {
            throw new BadRequestException("OTP verification required before password change.");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new BadRequestException("Password must be at least 8 characters long.");
        }

        User user = userRepo.findByEmailId(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BadRequestException("New password must be different from current password.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);

        otpStorageService.deleteOtpVerified(email);

        logger.info("Password changed successfully for email: {}", email);
        return "Password updated successfully";
    }

    private void authenticate(String email, String password) {
        try {
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(email, password);
            authenticationManager.authenticate(authToken);
        } catch (BadCredentialsException e) {
            logger.warn("Failed login attempt for email: {}", email);
            throw new BadCredentialsException("Invalid email or password");
        }
    }

    private String generateSecureOtp() {
        int otp = SECURE_RANDOM.nextInt(900000) + 100000;
        return String.valueOf(otp);
    }

    private void sendOtpEmail(String email, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(email);
            helper.setSubject("Your OTP for Password Reset - AppStarter");

            String htmlContent = buildOtpEmailHtml(otp, otpTtlMinutes);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            logger.debug("OTP email sent to: {}", email);
        } catch (MessagingException e) {
            logger.error("Failed to send OTP email to: {}", email, e);
            throw new RuntimeException("Failed to send OTP email", e);
        }
    }

    private String buildOtpEmailHtml(String otp, int ttlMinutes) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <title>Your OTP Code</title>
            </head>
            <body style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; line-height: 1.6; color: #333; max-width: 600px; margin: 0 auto; padding: 20px;">
                <div style="background: linear-gradient(135deg, #00466a 0%%, #006080 100%%); padding: 30px; border-radius: 10px 10px 0 0; text-align: center;">
                    <h1 style="color: #fff; margin: 0; font-size: 24px;">AppStarter</h1>
                </div>
                <div style="background: #f9f9f9; padding: 30px; border-radius: 0 0 10px 10px; border: 1px solid #e0e0e0; border-top: none;">
                    <h2 style="color: #00466a; margin-top: 0;">Password Reset OTP</h2>
                    <p>Hi there,</p>
                    <p>You requested to reset your password. Use the following One-Time Password (OTP) to complete the process:</p>
                    <div style="background: #00466a; color: #fff; font-size: 32px; font-weight: bold; letter-spacing: 8px; padding: 20px; text-align: center; border-radius: 8px; margin: 20px 0; font-family: 'Courier New', monospace;">
                        %s
                    </div>
                    <p><strong>This OTP expires in %d minutes.</strong></p>
                    <p>If you didn't request this, please ignore this email or contact support if you have concerns.</p>
                    <hr style="border: none; border-top: 1px solid #e0e0e0; margin: 20px 0;">
                    <p style="color: #888; font-size: 12px; margin: 0;">&copy; 2024 AppStarter. All rights reserved.</p>
                </div>
            </body>
            </html>
            """.formatted(otp, ttlMinutes);
    }
}