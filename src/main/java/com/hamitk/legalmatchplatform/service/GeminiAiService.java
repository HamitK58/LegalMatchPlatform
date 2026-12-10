package com.hamitk.legalmatchplatform.service;

import com.hamitk.legalmatchplatform.dto.AiAnalysisResponse;
import com.hamitk.legalmatchplatform.exception.ExternalServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GeminiAiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestClient restClient = RestClient.create();

    public AiAnalysisResponse analyzeLegalIssue(String userDescription) {
        String prompt = """
                Sen uzman bir Türk hukuku asistanısın. Aşağıdaki vatandaş sorununu analiz et.
                Sorunun hangi hukuk dalına girdiğini (Örn: İş Hukuku, Aile Hukuku, Ceza Hukuku, Miras Hukuku, Tüketici Hukuku, İcra ve İflas Hukuku, Gayrimenkul Hukuku, Bilişim Hukuku) belirle.
                Ayrıca avukatın hızlıca anlayabilmesi için sorunu 1-2 cümlelik resmi ve hukuki bir dille özetle.
                
                Cevabı SADECE aşağıdaki JSON formatında ver:
                {
                  "category": "Hukuk Dalı",
                  "summary": "Hukuki özet"
                }
                
                Vatandaşın Sorunu: "%s"
                """.formatted(userDescription);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                ),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json"
                )
        );

        try {
            String rawResponse = restClient.post()
                    .uri(apiUrl + "?key=" + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            JsonNode rootNode = objectMapper.readTree(rawResponse);
            String aiJsonText = rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

            return objectMapper.readValue(aiJsonText, AiAnalysisResponse.class);

        } catch (Exception e) {
            throw new ExternalServiceException("Yapay zeka analizi sırasında hata oluştu: " + e.getMessage(), e);
        }
    }
}