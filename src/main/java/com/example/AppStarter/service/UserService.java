package com.example.AppStarter.service;

import com.example.AppStarter.dto.RequestUser;
import com.example.AppStarter.dto.ResponceUser;
import com.example.AppStarter.entity.Role;
import com.example.AppStarter.entity.User;
import com.example.AppStarter.exception.ResourceAlreadyExistsException;
import com.example.AppStarter.exception.ResourceNotFoundException;
import com.example.AppStarter.repo.RoleRepo;
import com.example.AppStarter.repo.UserRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserService {
    @Autowired
    private UserRepo userRepo;

    @Autowired
    RoleRepo roleRepo;

    @Autowired
    ModelMapper modelMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public ResponceUser registerUser(RequestUser reqUser, String roleName) {

        if (userRepo.findByEmailId(reqUser.getEmailId()).isPresent()) {
            throw new ResourceAlreadyExistsException(String.format("Email %s already exists", reqUser.getEmailId()));
        }

        Role role = roleRepo.findByRole(roleName).orElseThrow(() -> new ResourceNotFoundException(String.format("Role %s Is Not Found", roleName)));
        User user = modelMapper.map(reqUser, User.class);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRoles(Set.of(role));
        user.setIsEnabled(true);

        User savedUser = userRepo.save(user);
        return modelMapper.map(savedUser, ResponceUser.class);
    }

    public List<ResponceUser> AllUsers() {
        return userRepo.findAll().stream().map(e -> {
            return modelMapper.map(e, ResponceUser.class);
        }).collect(Collectors.toList());
    }

    public ResponceUser findUserByEmail(String email) {
        User user = userRepo.findByEmailId(email)
                .orElseThrow(() -> new ResourceNotFoundException(String.format("User Not Found By Email %s", email)));
        return modelMapper.map(user, ResponceUser.class);
    }
}