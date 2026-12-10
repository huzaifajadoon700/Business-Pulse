
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Find user by email during login
    Optional<User> findByEmailIgnoreCase(String email);

    // Check whether an email is already registered
    boolean existsByEmailIgnoreCase(String email);

    long countByRoleIgnoreCase(String role);

}
