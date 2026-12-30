package com.benjamin.JobApplicationTracker.controller;

import com.benjamin.JobApplicationTracker.dto.RegisterRequest;
import com.benjamin.JobApplicationTracker.exception.UserAlreadyExistsException;
import com.benjamin.JobApplicationTracker.security.JwtService;
import com.benjamin.JobApplicationTracker.service.AuthService;
import com.benjamin.JobApplicationTracker.service.CustomUserDetailsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice tests for POST /auth/register (US-01).
 * No database, no real AuthService, no servlet/security filters in MockMvc.
 * JwtService and CustomUserDetailsService are mocked so that the JwtAuthenticationFilter
 * bean (scanned as a servlet Filter by @WebMvcTest) can be instantiated without JWT secret or DB.
 */
@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Tag("US-01")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @DisplayName("CA1 - email et mot de passe renseignés : 201 Created et corps de succès")
    void register_shouldReturn201AndSuccessBody_whenRequestIsValid() throws Exception {
        String body = """
                {"name": "Ben", "email": "ben@mail.com", "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value("201"))
                .andExpect(jsonPath("$.message").value("User registered successfully"));
    }

    @Test
    @DisplayName("CA1 - requête valide : les champs name, email et password sont délégués au service")
    void register_shouldDelegateRequestToService_whenRequestIsValid() throws Exception {
        String body = """
                {"name": "Ben", "email": "ben@mail.com", "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        ArgumentCaptor<RegisterRequest> captor = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(authService).register(captor.capture());
        RegisterRequest delegated = captor.getValue();
        assertThat(delegated.getName()).isEqualTo("Ben");
        assertThat(delegated.getEmail()).isEqualTo("ben@mail.com");
        assertThat(delegated.getPassword()).isEqualTo("password123");
    }

    @Test
    @DisplayName("R7 - la réponse HTTP ne contient jamais le mot de passe envoyé")
    void register_shouldNeverReturnPasswordInResponse() throws Exception {
        String rawPassword = "SuperSecretPassword42!";
        String body = """
                {"name": "Ben", "email": "ben@mail.com", "password": "%s"}
                """.formatted(rawPassword);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(content().string(not(containsString(rawPassword))))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("CA3 - email null : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenEmailIsNull() throws Exception {
        String body = """
                {"name": "Ben", "email": null, "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any(RegisterRequest.class));
    }

    @Test
    @DisplayName("CA3 - email absent du JSON : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenEmailIsMissing() throws Exception {
        String body = """
                {"name": "Ben", "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("CA3 - email vide : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenEmailIsEmpty() throws Exception {
        String body = """
                {"name": "Ben", "email": "", "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("CA3 - email composé d'espaces : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenEmailIsBlank() throws Exception {
        String body = """
                {"name": "Ben", "email": "   ", "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("CA3 - mot de passe null : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenPasswordIsNull() throws Exception {
        String body = """
                {"name": "Ben", "email": "ben@mail.com", "password": null}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("CA3 - mot de passe absent du JSON : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenPasswordIsMissing() throws Exception {
        String body = """
                {"name": "Ben", "email": "ben@mail.com"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("CA3 - mot de passe vide : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenPasswordIsEmpty() throws Exception {
        String body = """
                {"name": "Ben", "email": "ben@mail.com", "password": ""}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("CA3 - mot de passe composé d'espaces : 400 Bad Request et service non appelé")
    void register_shouldReturn400_whenPasswordIsBlank() throws Exception {
        String body = """
                {"name": "Ben", "email": "ben@mail.com", "password": "   "}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("CA4 - email déjà utilisé : 409 Conflict")
    void register_shouldReturn409_whenEmailAlreadyUsed() throws Exception {
        doThrow(new UserAlreadyExistsException("ben@mail.com"))
                .when(authService).register(any(RegisterRequest.class));

        String body = """
                {"name": "Ben", "email": "ben@mail.com", "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value(containsString("ben@mail.com")))
                .andExpect(jsonPath("$.statusCode").doesNotExist());
    }

    @Test
    @DisplayName("CA5 - email déjà utilisé avec d'autres majuscules : 409 Conflict")
    void register_shouldReturn409_whenEmailAlreadyUsedWithDifferentCase() throws Exception {
        doThrow(new UserAlreadyExistsException("ben@mail.com"))
                .when(authService).register(any(RegisterRequest.class));

        String body = """
                {"name": "Ben", "email": "Ben@mail.com", "password": "password123"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value(containsString("already exists")))
                .andExpect(jsonPath("$.statusCode").doesNotExist());
    }

    @Test
    @DisplayName("CA6 - requête contenant role ADMIN : 201 et délégation au service du seul RegisterRequest")
    void register_shouldIgnoreRoleInJsonAndDelegateToService() throws Exception {
        String body = """
                {"name": "Hacker", "email": "hacker@mail.com", "password": "password123", "role": "ADMIN"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        ArgumentCaptor<RegisterRequest> captor = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(authService).register(captor.capture());
        RegisterRequest delegated = captor.getValue();
        assertThat(delegated.getEmail()).isEqualTo("hacker@mail.com");
        assertThat(delegated.getPassword()).isEqualTo("password123");
    }

    @Test
    @DisplayName("CA6 - requête contenant userStatus/status APPROVED : 201 et délégation au service du seul RegisterRequest")
    void register_shouldIgnoreStatusInJsonAndDelegateToService() throws Exception {
        String body = """
                {"name": "Hacker", "email": "hacker@mail.com", "password": "password123", "userStatus": "APPROVED", "status": "APPROVED"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        ArgumentCaptor<RegisterRequest> captor = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(authService).register(captor.capture());
        RegisterRequest delegated = captor.getValue();
        assertThat(delegated.getEmail()).isEqualTo("hacker@mail.com");
        assertThat(delegated.getPassword()).isEqualTo("password123");
    }
}
