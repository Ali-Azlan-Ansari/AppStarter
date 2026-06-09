package com.example.AppStarter.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RequestUser {
    private String firstName;
    private String lastName;
    private String emailId;
    private String mobileNo;
    private String password;
}
