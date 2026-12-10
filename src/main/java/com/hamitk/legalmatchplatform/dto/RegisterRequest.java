package com.hamitk.legalmatchplatform.dto;

import com.hamitk.legalmatchplatform.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Ad alanı boş bırakılamaz.")
    @Size(max = 100, message = "Ad en fazla 100 karakter olabilir.")
    private String firstName;

    @NotBlank(message = "Soyad alanı boş bırakılamaz.")
    @Size(max = 100, message = "Soyad en fazla 100 karakter olabilir.")
    private String lastName;

    @NotBlank(message = "E-posta adresi boş bırakılamaz.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    private String email;

    @NotBlank(message = "Şifre boş bırakılamaz.")
    @Size(min = 8, max = 100, message = "Şifre en az 8, en fazla 100 karakter olmalıdır.")
    private String password;

    @NotNull(message = "Kullanıcı rolü seçilmelidir.")
    private UserRole role;

    // Eğer role ROLE_LAWYER ise doldurulacak alan (Client için null kalabilir)
    private String barRegistrationNumber;
}