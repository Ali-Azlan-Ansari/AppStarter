package com.example.AppStarter.config;

import com.example.AppStarter.dto.RequestUser;
import com.example.AppStarter.entity.User;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ModelMapperConfig {
    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();

        // Configure ModelMapper to skip mapping the 'id' field when mapping from CustomerRequestUser to User
        modelMapper.createTypeMap(RequestUser.class, User.class)
                .addMappings(mapper -> mapper.skip(User::setId));

        return modelMapper;
    }
}
