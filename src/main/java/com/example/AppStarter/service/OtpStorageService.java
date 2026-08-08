package com.example.AppStarter.service;

import io.lettuce.core.api.sync.RedisCommands;
import io.lettuce.core.api.StatefulRedisConnection;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class OtpStorageService {

    private final RedisCommands<String, String> redisCommands;
    private final long otpTtlSeconds;

    public OtpStorageService(StatefulRedisConnection<String, String> redisConnection,
                             @Value("${app.otp.ttl-minutes:5}") long otpTtlMinutes) {
        this.redisCommands = redisConnection.sync();
        this.otpTtlSeconds = otpTtlMinutes * 60;
    }

    public void storeOtp(String email, String otp) {
        String key = "otp:" + email;
        redisCommands.setex(key, otpTtlSeconds, otp);
    }

    public Optional<String> getOtp(String email) {
        String key = "otp:" + email;
        String otp = redisCommands.get(key);
        return Optional.ofNullable(otp);
    }

    public void deleteOtp(String email) {
        String key = "otp:" + email;
        redisCommands.del(key);
    }

    public void storeOtpVerified(String email) {
        String key = "otp:verified:" + email;
        redisCommands.setex(key, 600, "true"); // 10 minutes = 600 seconds
    }

    public boolean isOtpVerified(String email) {
        String key = "otp:verified:" + email;
        return Boolean.TRUE.equals(redisCommands.exists(key) > 0);
    }

    public void deleteOtpVerified(String email) {
        String key = "otp:verified:" + email;
        redisCommands.del(key);
    }

    public void incrementOtpAttempts(String email) {
        String key = "otp:attempts:" + email;
        redisCommands.incr(key);
        redisCommands.expire(key, otpTtlSeconds);
    }

    public long getOtpAttempts(String email) {
        String key = "otp:attempts:" + email;
        String attempts = redisCommands.get(key);
        return attempts != null ? Long.parseLong(attempts) : 0;
    }

    public void resetOtpAttempts(String email) {
        String key = "otp:attempts:" + email;
        redisCommands.del(key);
    }
}