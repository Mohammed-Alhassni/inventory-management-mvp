package com.team7.backend.controllers;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.team7.backend.entities.User;
import com.team7.backend.repositories.UserRepository;

@RestController
@RequestMapping("/users")
public class UserController {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  // 🔹 Only ADMIN can see all users
  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public List<User> getAllUsers() {
    return userRepository.findByDeletedFalse();
  }

  // 🔹 Only ADMIN can get user by ID
  @GetMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public User getUserById(@PathVariable Integer id) {
    return userRepository.findByIdAndDeletedFalse(id)
      .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
  }

  // 🔹 Only ADMIN can create users
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public User createUser(@RequestBody User user) {
    // Hash the raw password before saving
    String rawPassword = user.getPasswordHash();
    user.setPasswordHash(passwordEncoder.encode(rawPassword));

    // Ensure role is uppercase and valid
    String role = user.getRole().toUpperCase();
    if (!role.equals("ADMIN") && !role.equals("USER")) {
      throw new IllegalArgumentException("Role must be ADMIN or USER");
    }
    user.setRole(role);

    return userRepository.save(user);
  }

  // 🔹 Only ADMIN can update users
  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public User updateUser(@PathVariable Integer id, @RequestBody User updatedUser) {
    return userRepository.findByIdAndDeletedFalse(id)
      .map(user -> {
        user.setEmail(updatedUser.getEmail());
        user.setName(updatedUser.getName());
        user.setPhone(updatedUser.getPhone());

        // ✅ If password is provided, hash it before saving
        if (updatedUser.getPasswordHash() != null && !updatedUser.getPasswordHash().isBlank()) {
          // Hash the raw password before saving
          String rawPassword = updatedUser.getPasswordHash();
          user.setPasswordHash(passwordEncoder.encode(rawPassword));
        }

        // ✅ Validate and set role (ADMIN or USER)
        if (updatedUser.getRole() != null) {
          String role = updatedUser.getRole().toUpperCase();
          if (!role.equals("ADMIN") && !role.equals("USER")) {
            throw new IllegalArgumentException("Role must be ADMIN or USER");
          }
          user.setRole(role);
        }

        return userRepository.save(user);
      })
      .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
  }


  // 🔹 Only ADMIN can delete users (soft delete)
  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public void deleteUser(@PathVariable Integer id) {
    userRepository.findByIdAndDeletedFalse(id)
      .ifPresentOrElse(user -> {
        user.setDeleted(true);
        userRepository.save(user);
      }, () -> {
        throw new RuntimeException("User not found with id: " + id);
      });
  }
}
