package com.example.AppStarter.Service;

import com.example.AppStarter.Entity.Role;
import com.example.AppStarter.Entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import com.example.AppStarter.Repo.UserRepo;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepo userRepo;

    @Override
    public UserDetails loadUserByUsername(String emailId) throws UsernameNotFoundException {
        return userRepo.findByEmailId(emailId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

    }
}