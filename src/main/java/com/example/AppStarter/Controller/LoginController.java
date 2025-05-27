package com.example.AppStarter.Controller;

import com.example.AppStarter.Components.JwtHelper;
import com.example.AppStarter.DTO.JwtRequest;
import com.example.AppStarter.DTO.JwtResponse;
import com.example.AppStarter.Entity.User;
import com.example.AppStarter.Service.EmailService;
import com.example.AppStarter.Service.UserService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/auth")
public class LoginController {
    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private AuthenticationManager manager;

    @Autowired
    private UserService userService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private JwtHelper helper;

    private Logger logger = LoggerFactory.getLogger(LoginController.class);


    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(@RequestBody JwtRequest request) {

        this.doAuthenticate(request.getEmail(), request.getPassword());


        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        String token = this.helper.generateToken(userDetails);

        JwtResponse response = JwtResponse.builder()
                .jwtToken(token)
                .username(userDetails.getUsername()).build();
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/generate-otp")
    public ResponseEntity<String> generateOTP(@RequestParam String email,HttpSession session){

        Optional<User> user = userService.findUserByEmail(email);

        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User is not registered");
        }

        int otp = ThreadLocalRandom.current().nextInt(100000, 1000000);

        String message = "<div style=\"font-family: Helvetica,Arial,sans-serif;min-width:1000px;overflow:auto;line-height:2\">"
                + "  <div style=\"margin:50px auto;width:70%;padding:20px 0\">"
                + "    <div style=\"border-bottom:1px solid #eee\">"
                + "      <a href=\"\" style=\"font-size:1.4em;color: #00466a;text-decoration:none;font-weight:600\">Starter App</a>"
                + "    </div>"
                + "    <p style=\"font-size:1.1em\">Hi,</p>"
                + "    <p>Thank you for choosing Your Brand. Use the following OTP to complete your Sign Up procedures</p>"
                + "    <h2 style=\"background: #00466a;margin: 0 auto;width: max-content;padding: 0 10px;color: #fff;border-radius: 4px;\">"
                + otp + "</h2>"
                + "    <p style=\"font-size:0.9em;\">Regards,<br />Starter App</p>"
                + "    <hr style=\"border:none;border-top:1px solid #eee\" />"
                + "    <div style=\"float:right;padding:8px 0;color:#aaa;font-size:0.8em;line-height:1;font-weight:300\">"
                + "      <p>Your Brand Inc</p>"
                + "      <p>1600 Amphitheatre Parkway</p>"
                + "      <p>California</p>"
                + "    </div>"
                + "  </div>"
                + "</div>";

        boolean emailSent = emailService.sendEmail("OTP from Starter App", message, email, "lionogamerz2004@gmail.com");

        if (emailSent) {
            session.setAttribute("otp", otp);
            session.setAttribute("otpCreatedTime", System.currentTimeMillis());
            session.setAttribute("email", email);
            session.removeAttribute("otpVerified"); // reset old verification
            return ResponseEntity.ok("OTP sent successfully, please verify.");
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to send OTP. Please check your email.");
        }
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<String> verifyOTP(@RequestParam Integer myOtp,HttpSession session){
        Integer validOtp = (Integer) session.getAttribute("otp");
        Long otpCreatedTime = (Long) session.getAttribute("otpCreatedTime");

        if (validOtp == null || otpCreatedTime == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("No OTP found or already expired.");
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime - otpCreatedTime > 2 * 60 * 1000) {
            // Expired
            session.removeAttribute("otp");
            session.removeAttribute("otpCreatedTime");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("OTP expired. Please request a new one.");
        }

        if (validOtp.equals(myOtp)) {
            session.setAttribute("otpVerified", true);
            return ResponseEntity.ok("OTP verified successfully.");
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid OTP.");
    }

    @PatchMapping("/change-password")
    public ResponseEntity<String> changePassword(@RequestParam String newPassword,HttpSession session){
        Boolean otpVerified=(Boolean) session.getAttribute("otpVerified");
        try {
            if(otpVerified!=null && otpVerified.equals(true)) {
                userService.updatePassword(newPassword, session);
                session.removeAttribute("otp");
                session.removeAttribute("otpVerified");
                session.removeAttribute("email");
                return ResponseEntity.ok("Password Is Updated Successfully");
            }else {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied. OTP verification required.");
            }
        } catch (RuntimeException e) {
            throw new RuntimeException(e);
        }

    }

    private void doAuthenticate(String email, String password) {

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(email, password);
        try {
            manager.authenticate(authentication);


        } catch (BadCredentialsException e) {
            throw new BadCredentialsException(" Invalid Username or Password  !!");
        }

    }

    @ExceptionHandler(BadCredentialsException.class)
    public String exceptionHandler() {
        return "Credentials Invalid !!";
    }

}
