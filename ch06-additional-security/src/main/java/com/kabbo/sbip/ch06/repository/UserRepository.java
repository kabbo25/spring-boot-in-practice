package com.kabbo.sbip.ch06.repository;

import com.kabbo.sbip.ch06.model.ApplicationUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<ApplicationUser, Long>
{
        Optional<ApplicationUser> findByUsername(String username);
        boolean existsByUsernameOrEmail(String username, String email);

}
