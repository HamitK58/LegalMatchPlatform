package com.hamitk.legalmatchplatform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExpertiseUpdateRequest {

    @NotNull(message = "Uzmanlık alanları listesi boş olamaz.")
    @NotEmpty(message = "En az bir uzmanlık alanı seçilmelidir.")
    @Size(max = 20, message = "En fazla 20 uzmanlık alanı seçilebilir.")
    private Set<@NotBlank(message = "Uzmanlık alanı adı boş olamaz.") String> expertiseNames;
}