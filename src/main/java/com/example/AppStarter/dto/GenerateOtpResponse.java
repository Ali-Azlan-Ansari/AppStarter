package com.example.AppStarter.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GenerateOtpResponse {
    private String message;
    private int expiresInMinutes;
}