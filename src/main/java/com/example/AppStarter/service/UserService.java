package com.example.AppStarter.service;

import com.example.AppStarter.dto.RequestUser;
import com.example.AppStarter.dto.ResponceUser;
import com.example.AppStarter.entity.Role;
import com.example.AppStarter.entity.User;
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

    public ResponceUser registerUser(RequestUser reqUser,String RoleName) {

        if (userRepo.findByEmailId(reqUser.getEmailId()).isPresent()) {
            throw new RuntimeException("Email already exists");
        }

        Optional<Role> role = roleRepo.findByRole(RoleName);
        if (role.isPresent()) {

            User user = modelMapper.map(reqUser, User.class);
            user.setPassword(passwordEncoder.encode(user.getPassword()));
            user.setRoles(Set.of(role.get()));
            user.setIsEnabled(true);
            User savedUser = userRepo.save(user);
            return modelMapper.map(savedUser, ResponceUser.class);

        } else {
            throw new RuntimeException("Role CUSTOMER Is Not Found");
        }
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

    public Optional<User> findUserByEmail(String email){
        Optional<User> user = userRepo.findByEmailId(email);
        if(user.isPresent()){
            return user;
        }
        throw new RuntimeException("User Not Found");
    }

    public void updatePassword(String newPassword, HttpSession session){
        String email=(String) session.getAttribute("email");
        Optional<User> user=userRepo.findByEmailId(email);
        if(user.isPresent()){
            user.get().setPassword(passwordEncoder.encode(newPassword));
            userRepo.save(user.get());
            return;
        }
        throw new RuntimeException("User Not Found");
    }
}
