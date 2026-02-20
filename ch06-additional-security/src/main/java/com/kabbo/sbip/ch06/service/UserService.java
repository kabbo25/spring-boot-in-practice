package com.kabbo.sbip.ch06.service;

import com.kabbo.sbip.ch06.dto.UserDto;
import com.kabbo.sbip.ch06.model.ApplicationUser;
import com.kabbo.sbip.ch06.result.Result;

public interface UserService {
    Result<ApplicationUser> createUser(UserDto userDto);
    Result<ApplicationUser> findByUsername(String username);
//    long updatePassword(String username, String newPassword);
}
