package com.team7.backend.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.team7.backend.entities.User;

public interface UserRepository extends JpaRepository<User, Integer> {

  // Only active (not deleted) users
  List<User> findByDeletedFalse();

  // Find by email (only active users)
  Optional<User> findByEmailAndDeletedFalse(String email);

  // Find by email (including deleted users - for authentication)
  Optional<User> findByEmail(String email);

  // Find by ID (only active users)
  Optional<User> findByIdAndDeletedFalse(Integer id);
}
