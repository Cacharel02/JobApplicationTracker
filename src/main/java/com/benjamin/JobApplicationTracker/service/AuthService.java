package com.benjamin.JobApplicationTracker.service;

import com.benjamin.JobApplicationTracker.dto.AuthResponse;
import com.benjamin.JobApplicationTracker.dto.LoginRequest;
import com.benjamin.JobApplicationTracker.dto.RegisterRequest;
import com.benjamin.JobApplicationTracker.entity.Role;
import com.benjamin.JobApplicationTracker.entity.User;
import com.benjamin.JobApplicationTracker.entity.UserStatus;
import com.benjamin.JobApplicationTracker.exception.UserAlreadyExistsException;
import com.benjamin.JobApplicationTracker.repository.UserRepository;
import com.benjamin.JobApplicationTracker.security.JwtService;
import com.benjamin.JobApplicationTracker.security.SecurityUser;
import com.benjamin.JobApplicationTracker.util.EmailNormalizer;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@AllArgsConstructor
public class AuthService {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthenticationManager authenticationManager;
    private JwtService jwtService;

    public void register(RegisterRequest registerRequest) {
        String rawEmail = registerRequest.getEmail();
        String normalizedEmail = EmailNormalizer.normalize(rawEmail);

        if (userRepository.findByEmail(rawEmail).isPresent()
                || (!Objects.equals(normalizedEmail, rawEmail)
                    && userRepository.findByEmail(normalizedEmail).isPresent())) {
            throw new UserAlreadyExistsException(normalizedEmail);
        }

        User user = new User();
        user.setName(registerRequest.getName());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        user.setRole(Role.SIMPLE_USER);
        user.setUserStatus(UserStatus.PENDING);
        
        userRepository.save(user);
    }

    public AuthResponse login(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        EmailNormalizer.normalize(loginRequest.getEmail()),
                        loginRequest.getPassword()
                )
        );

        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        String token = jwtService.generateToken(securityUser);
        
        return new AuthResponse(token);
    }
}
