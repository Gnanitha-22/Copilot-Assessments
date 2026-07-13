package com.example.authservice.config;

import com.example.authservice.model.Role;
import com.example.authservice.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {
    @Bean
    public CommandLineRunner seedRoles(RoleRepository roleRepository) {
        return args -> {
            if (roleRepository.findByName(Role.RoleName.ADMIN).isEmpty()) {
                roleRepository.save(new Role(Role.RoleName.ADMIN));
            }
            if (roleRepository.findByName(Role.RoleName.CUSTOMER).isEmpty()) {
                roleRepository.save(new Role(Role.RoleName.CUSTOMER));
            }
        };
    }
}
