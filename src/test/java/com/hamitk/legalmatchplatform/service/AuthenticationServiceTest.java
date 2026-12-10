package com.hamitk.legalmatchplatform.service;

import com.hamitk.legalmatchplatform.dto.AuthenticationRequest;
import com.hamitk.legalmatchplatform.dto.AuthenticationResponse;
import com.hamitk.legalmatchplatform.dto.RegisterRequest;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.UserRole;
import com.hamitk.legalmatchplatform.exception.ConflictException;
import com.hamitk.legalmatchplatform.repository.UserRepository;
import com.hamitk.legalmatchplatform.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    void register_Client_ShouldSaveAsVerifiedTrueAndReturnToken() {
        RegisterRequest request = RegisterRequest.builder()
                .firstName("Ahmet")
                .lastName("Yılmaz")
                .email("ahmet@test.com")
                .password("StrongPass123")
                .role(UserRole.ROLE_CLIENT)
                .build();

        when(userRepository.findByEmail("ahmet@test.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("StrongPass123")).thenReturn("hashed-pw");
        when(jwtService.generateToken(any(User.class))).thenReturn("mock-jwt-token");

        AuthenticationResponse response = authenticationService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User savedUser = captor.getValue();

        assertEquals(Boolean.TRUE, savedUser.getVerified());
        assertEquals(UserRole.ROLE_CLIENT, savedUser.getRole());
        assertEquals("hashed-pw", savedUser.getPassword());
        assertEquals(0.0, savedUser.getMeritScore());
        assertNotNull(savedUser.getExpertiseAreas());
        assertEquals("mock-jwt-token", response.getToken());
    }

    @Test
    void register_LawyerWithoutBarNumber_ShouldThrowIllegalArgumentException() {
        RegisterRequest request = RegisterRequest.builder()
                .firstName("Sahte")
                .lastName("Avukat")
                .email("sahte@test.com")
                .password("StrongPass123")
                .role(UserRole.ROLE_LAWYER)
                .barRegistrationNumber("   ")
                .build();

        when(userRepository.findByEmail("sahte@test.com")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> authenticationService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_ValidLawyer_ShouldSaveAsVerifiedFalse() {
        RegisterRequest request = RegisterRequest.builder()
                .firstName("Zeynep")
                .lastName("Kaya")
                .email("zeynep.av@test.com")
                .password("StrongPass123")
                .role(UserRole.ROLE_LAWYER)
                .barRegistrationNumber(" 34-54321 ")
                .build();

        when(userRepository.findByEmail("zeynep.av@test.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("StrongPass123")).thenReturn("hashed-pw");
        when(jwtService.generateToken(any(User.class))).thenReturn("lawyer-jwt-token");

        AuthenticationResponse response = authenticationService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User savedLawyer = captor.getValue();

        assertEquals(Boolean.FALSE, savedLawyer.getVerified());
        assertEquals("34-54321", savedLawyer.getBarRegistrationNumber());
        assertEquals("lawyer-jwt-token", response.getToken());
    }

    @Test
    void register_DuplicateEmail_ShouldThrowConflictException() {
        RegisterRequest request = RegisterRequest.builder()
                .firstName("Test")
                .lastName("User")
                .email("mevcut@test.com")
                .password("StrongPass123")
                .role(UserRole.ROLE_CLIENT)
                .build();

        when(userRepository.findByEmail("mevcut@test.com"))
                .thenReturn(Optional.of(User.builder().id(99L).email("mevcut@test.com").build()));

        assertThrows(ConflictException.class, () -> authenticationService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void authenticate_InvalidCredentials_ShouldPropagateBadCredentialsException() {
        AuthenticationRequest request = AuthenticationRequest.builder()
                .email("ahmet@test.com")
                .password("YanlisSifre")
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> authenticationService.authenticate(request));
        verify(jwtService, never()).generateToken(any());
    }
}
