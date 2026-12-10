package com.hamitk.legalmatchplatform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateTicketRequest {

    @NotBlank(message = "Talep başlığı boş bırakılamaz.")
    @Size(min = 3, max = 255, message = "Talep başlığı 3 ile 255 karakter arasında olmalıdır.")
    private String title;

    @NotBlank(message = "Talep açıklaması boş bırakılamaz.")
    @Size(min = 10, max = 5000, message = "Talep açıklaması 10 ile 5000 karakter arasında olmalıdır.")
    private String description;
}