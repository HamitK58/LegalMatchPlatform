package com.hamitk.legalmatchplatform.service;

import com.hamitk.legalmatchplatform.dto.AuthenticationRequest;
import com.hamitk.legalmatchplatform.dto.AuthenticationResponse;
import com.hamitk.legalmatchplatform.dto.RegisterRequest;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.UserRole;
import com.hamitk.legalmatchplatform.exception.ConflictException;
import com.hamitk.legalmatchplatform.exception.ResourceNotFoundException;
import com.hamitk.legalmatchplatform.repository.UserRepository;
import com.hamitk.legalmatchplatform.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthenticationResponse register(RegisterRequest request) {
        if (repository.findByEmail(request.getEmail()).isPresent()) {
            throw new ConflictException("Bu e-posta adresi ile zaten kayıtlı bir kullanıcı bulunmaktadır.");
        }

        boolean isLawyer = request.getRole() == UserRole.ROLE_LAWYER;
        if (isLawyer && (request.getBarRegistrationNumber() == null || request.getBarRegistrationNumber().isBlank())) {
            throw new IllegalArgumentException("Avukat kaydı için baro sicil numarası zorunludur.");
        }

        // DTO'dan gelen verilerle veritabanına kaydedilecek User nesnesini oluştur
        var user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword())) // Şifreyi açık metin kaydetmiyoruz, Hashliyoruz!
                .role(request.getRole())
                .barRegistrationNumber(isLawyer ? request.getBarRegistrationNumber().trim() : request.getBarRegistrationNumber())
                .verified(!isLawyer)
                .build();

        repository.save(user); // Veritabanına kaydet

        // Kayıt başarılı, ona bir token üret ve ver
        var jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        // Spring Security'nin AuthenticationManager'ı ile email ve şifre doğrulaması yap
        // Eğer şifre yanlışsa burada otomatik olarak hata (Exception) fırlatır
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        // Şifre doğruysa, kullanıcıyı veritabanından bul
        var user = repository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));

        // Kullanıcıya yeni bir token üret ve döndür
        var jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }
}