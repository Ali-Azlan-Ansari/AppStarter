package com.example.AppStarter.Service;

import com.example.AppStarter.DTO.Roles;
import com.example.AppStarter.Entity.Role;
import com.example.AppStarter.Entity.User;
import com.example.AppStarter.Repo.RoleRepo;
import com.example.AppStarter.Repo.UserRepo;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class UserService {
    @Autowired
    private UserRepo userRepo;

    @Autowired
    RoleRepo roleRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public User registerCustomer(User user){
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        Optional<Role> role=roleRepo.findByRole("CUSTOMER");
        if(role.isPresent()) {
            if(user.getRoles().contains(role.get()) && user.getRoles().size()==1) {
                User savedUser=userRepo.save(user);
                return savedUser;
            }else {
                throw new  RuntimeException("You Did Not Provide Correct Role");
            }
        }else {
            throw new  RuntimeException("Role Is Not Found");
        }

    }

    public User registerAdmin(User user){
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        Optional<Role> role=roleRepo.findByRole("ADMIN");
        if(role.isPresent()) {
            if(user.getRoles().contains(role.get()) && user.getRoles().size()==1) {
                User savedUser=userRepo.save(user);
                return savedUser;
            }else {
                throw new  RuntimeException("You Did Not Provide Correct Role");
            }
        }else {
            throw new  RuntimeException("Role Is Not Found");
        }

    }

    public List<User> AllUsers(){
        return userRepo.findAll();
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
