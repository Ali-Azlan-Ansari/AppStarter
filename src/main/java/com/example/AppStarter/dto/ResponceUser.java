package com.example.AppStarter.dto;

import com.example.AppStarter.entity.Role;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResponceUser {
    private Integer id;
    private String firstName;
    private String lastName;
    private String emailId;
    private String mobileNo;
    private Boolean isEnabled;
    private Set<Role> roles = new HashSet<>();
}
