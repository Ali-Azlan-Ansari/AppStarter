package com.example.AppStarter.service;

import com.example.AppStarter.dto.RequestUser;
import com.example.AppStarter.dto.ResponceUser;
import com.example.AppStarter.entity.Role;
import com.example.AppStarter.entity.User;
import com.example.AppStarter.exception.ResourceAlreadyExistsException;
import com.example.AppStarter.exception.ResourceNotFoundException;
import com.example.AppStarter.repo.RoleRepo;
import com.example.AppStarter.repo.UserRepo;
import jakarta.servlet.http.HttpSession;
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

    public ResponceUser registerUser(RequestUser reqUser,String roleName) {

        if (userRepo.findByEmailId(reqUser.getEmailId()).isPresent()) {
            throw new ResourceAlreadyExistsException(String.format("Email %s already exists",reqUser.getEmailId()));
        }

        Role role = roleRepo.findByRole(roleName).orElseThrow(()-> new ResourceNotFoundException(String.format("Role %s Is Not Found", roleName)));
        User user = modelMapper.map(reqUser, User.class);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRoles(Set.of(role));
        user.setIsEnabled(true);

        User savedUser = userRepo.save(user);
        return modelMapper.map(savedUser, ResponceUser.class);
    }




//    public User registerAdmin(User user){
//        user.setPassword(passwordEncoder.encode(user.getPassword()));
//        Optional<Role> role=roleRepo.findByRole("ADMIN");
//        if(role.isPresent()) {
//            if(user.getRoles().contains(role.get()) && user.getRoles().size()==1) {
//                user.setIsEnabled(true); // Set isEnabled to true for new admin registrations
//                User savedUser=userRepo.save(user);
//                return savedUser;
//            }else {
//                throw new  RuntimeException("You Did Not Provide Correct Role");
//            }
//        }else {
//            throw new  RuntimeException("Role Is Not Found");
//        }
//
//    }

    public List<ResponceUser> AllUsers(){
        return userRepo.findAll().stream().map( e->{
           return modelMapper.map(e,ResponceUser.class);
        }).collect(Collectors.toList());
    }

    public ResponceUser findUserByEmail(String email) {
        User user = userRepo.findByEmailId(email)
                .orElseThrow(() -> new ResourceNotFoundException(String.format("User Not Found By Email %s", email)));
        return modelMapper.map(user, ResponceUser.class);
    }

    public void updatePassword(String newPassword, HttpSession session) {
        String email = (String) session.getAttribute("email");

        User user = userRepo.findByEmailId(email)
                .orElseThrow(() -> new ResourceNotFoundException(String.format("User Not Found By Email %s", email)));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);
    }
}
