package com.kabbo.sbip.ch06.service.impl;

import com.kabbo.sbip.ch06.model.ApplicationUser;
import com.kabbo.sbip.ch06.result.Result;
import com.kabbo.sbip.ch06.service.UserService;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserService userService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Result<ApplicationUser> applicationUser=userService.findByUsername(username);
        if(!applicationUser.isSuccess()){
           throw new UsernameNotFoundException(applicationUser.getError()) ;
        }
        ApplicationUser existingUser = applicationUser.getValue();
        return User
                .withUsername(existingUser.getUsername())
                .password(existingUser.getPassword())
                .roles("USER")
                .build();
    }
}
