
package com.example.campuslostfound.controller;

import java.util.Map;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.example.campuslostfound.dto.RegisterRequest;
import com.example.campuslostfound.dto.LoginRequest;
import com.example.campuslostfound.model.User;
import com.example.campuslostfound.repository.UserRepository;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Register
    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody RegisterRequest request) {

        if (request.getName() == null ||
            request.getName().isBlank() ||
            request.getEmail() == null ||
            request.getEmail().isBlank() ||
            request.getPassword() == null ||
            request.getPassword().isBlank()) {

            return ResponseEntity.badRequest().body(
                Map.of("message", "Please fill in all fields."));
        }

        String email = request.getEmail()
                .trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(
                Map.of("message", "Email already exists."));
        }

        User user = new User();

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(
            passwordEncoder.encode(request.getPassword())
        );

        userRepository.save(user);

        return ResponseEntity.ok(
            Map.of("message", "Registration successful."));
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        if (request.getEmail() == null ||
            request.getPassword() == null) {

            return ResponseEntity.badRequest().body(
                Map.of("message", "Please enter email and password."));
        }

        String email = request.getEmail()
                .trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email);

        if (user == null ||
            !passwordEncoder.matches(
                request.getPassword(), user.getPassword())) {

            return ResponseEntity.status(401).body(
                Map.of("message", "Invalid email or password."));
        }

        // Create login session
        var authentication =
            new UsernamePasswordAuthenticationToken(
                user.getEmail(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );

        SecurityContext context =
            SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        httpRequest.getSession(true);
        httpRequest.changeSessionId();

        new HttpSessionSecurityContextRepository()
            .saveContext(context, httpRequest, httpResponse);

        return ResponseEntity.ok(Map.of(
            "message", "Login successful.",
            "id", user.getId(),
            "name", user.getName(),
            "email", user.getEmail()
        ));
    }

	 // Logout
	 @PostMapping("/logout")
	 public ResponseEntity<?> logout(HttpServletRequest request) {
	
	     var session = request.getSession(false);
	
	     if (session != null) {
	         session.invalidate();
	     }
	
	     SecurityContextHolder.clearContext();
	
	     return ResponseEntity.ok(
	         Map.of("message", "Logout successful."));
	 }
	
	 // Get current user
	 @GetMapping("/me")
	 public ResponseEntity<?> getCurrentUser() {
	
	     var authentication =
	         SecurityContextHolder.getContext().getAuthentication();
	
	     if (authentication == null ||
	         !authentication.isAuthenticated()) {
	
	         return ResponseEntity.status(401).build();
	     }
	
	     User user = userRepository.findByEmail(
	         authentication.getName());
	
	     if (user == null) {
	         return ResponseEntity.status(401).build();
	     }
	
	     return ResponseEntity.ok(Map.of(
	         "id", user.getId(),
	         "name", user.getName(),
	         "email", user.getEmail()
	     ));
	 }

}
