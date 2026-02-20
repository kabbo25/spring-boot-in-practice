package com.kabbo.sbip.ch06.service.impl;

import com.kabbo.sbip.ch06.dto.UserDto;
import com.kabbo.sbip.ch06.model.ApplicationUser;
import com.kabbo.sbip.ch06.repository.UserRepository;
import com.kabbo.sbip.ch06.service.UserService;
import com.kabbo.sbip.ch06.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
public class DefaultUserService implements UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Result<ApplicationUser> createUser(UserDto userDto) {
        boolean exists = userRepository.existsByUsernameOrEmail(userDto.username(), userDto.email());
        if (exists) {
            return Result.failure("User already exists with that username or email");
        }

        ApplicationUser user = new ApplicationUser();
        user.setUsername(userDto.username());
        user.setEmail(userDto.email());
        user.setPassword(passwordEncoder.encode(userDto.password()));
        return Result.ok(userRepository.save(user));
    }

    @Override
    public Result<ApplicationUser> findByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(Result::ok)
                .orElse(Result.failure("User not found"));

    }



//    @Override
//    public long updatePassword(String username, String newPassword) {
//        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
//        CriteriaUpdate<ApplicationUser> update =cb.createCriteriaUpdate(ApplicationUser.class);
//        Root<ApplicationUser> root = update.getRoot();
//        update.set(root.get("password"),newPassword);
//        update.where(cb.equal(root.get("password"),newPassword));
//
//        return entityManager.createQuery(update).executeUpdate();
//    }
}
