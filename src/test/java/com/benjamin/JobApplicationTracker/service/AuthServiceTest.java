package com.benjamin.JobApplicationTracker.service;

import com.benjamin.JobApplicationTracker.dto.RegisterRequest;
import com.benjamin.JobApplicationTracker.entity.Role;
import com.benjamin.JobApplicationTracker.entity.User;
import com.benjamin.JobApplicationTracker.entity.UserStatus;
import com.benjamin.JobApplicationTracker.exception.UserAlreadyExistsException;
import com.benjamin.JobApplicationTracker.repository.UserRepository;
import com.benjamin.JobApplicationTracker.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@Tag("US-01")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("CA1 - email et mot de passe renseignés : compte enregistré en PENDING avec rôle SIMPLE_USER")
    void register_shouldSavePendingSimpleUser_whenRequestIsValid() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("ben@mail.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("ben@mail.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals("Ben", saved.getName());
        assertEquals("ben@mail.com", saved.getEmail());
        assertEquals(UserStatus.PENDING, saved.getUserStatus());
        assertEquals(Role.SIMPLE_USER, saved.getRole());
    }

    @Test
    @DisplayName("CA2 - le mot de passe enregistré est différent du mot de passe envoyé")
    void register_shouldEncodePassword_beforeSaving() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("ben@mail.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("ben@mail.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertNotEquals("password123", saved.getPassword());
        assertEquals("hashed-password", saved.getPassword());
        verify(passwordEncoder).encode("password123");
    }

    @Test
    @DisplayName("CA3 - email null : inscription refusée, aucun compte créé")
    void register_shouldReject_whenEmailIsNull() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail(null);
        request.setPassword("password123");

        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA3 - email vide : inscription refusée, aucun compte créé")
    void register_shouldReject_whenEmailIsEmpty() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("");
        request.setPassword("password123");

        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA3 - email composé d'espaces : inscription refusée, aucun compte créé")
    void register_shouldReject_whenEmailIsBlank() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("   ");
        request.setPassword("password123");

        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA3 - mot de passe null : inscription refusée, aucun compte créé")
    void register_shouldReject_whenPasswordIsNull() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("ben@mail.com");
        request.setPassword(null);

        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA3 - mot de passe vide : inscription refusée, aucun compte créé")
    void register_shouldReject_whenPasswordIsEmpty() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("ben@mail.com");
        request.setPassword("");

        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA3 - mot de passe composé d'espaces : inscription refusée, aucun compte créé")
    void register_shouldReject_whenPasswordIsBlank() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("ben@mail.com");
        request.setPassword("   ");

        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA4 - email déjà utilisé : inscription refusée, aucun compte créé")
    void register_shouldThrowUserAlreadyExistsException_whenEmailAlreadyUsed() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("ben@mail.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("ben@mail.com")).thenReturn(Optional.of(new User()));

        assertThrows(UserAlreadyExistsException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA5 - email déjà utilisé avec d'autres majuscules : inscription refusée, aucun compte créé")
    void register_shouldThrowUserAlreadyExistsException_whenEmailAlreadyUsedWithDifferentCase() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ben");
        request.setEmail("Ben@mail.com");
        request.setPassword("password123");

        User existingUser = new User();
        existingUser.setEmail("ben@mail.com");
        when(userRepository.findByEmail("ben@mail.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.findByEmail("Ben@mail.com")).thenReturn(Optional.empty());

        assertThrows(UserAlreadyExistsException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("CA6 - la requête ne crée jamais un compte ADMIN ou APPROVED")
    void register_shouldAlwaysCreatePendingSimpleUser_neverAdminOrApproved() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Hacker");
        request.setEmail("hacker@mail.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("hacker@mail.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals(Role.SIMPLE_USER, saved.getRole());
        assertNotEquals(Role.ADMIN, saved.getRole());
        assertEquals(UserStatus.PENDING, saved.getUserStatus());
        assertNotEquals(UserStatus.APPROVED, saved.getUserStatus());
    }
}
