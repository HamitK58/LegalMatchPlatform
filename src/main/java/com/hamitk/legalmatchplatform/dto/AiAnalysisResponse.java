package com.hamitk.legalmatchplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AiAnalysisResponse {
    // Örn: "İş Hukuku", "Aile Hukuku", "Ceza Hukuku"
    private String category;

    // Vatandaşın uzun metninin avukat için 1-2 cümlelik hukuki özeti
    private String summary;
}