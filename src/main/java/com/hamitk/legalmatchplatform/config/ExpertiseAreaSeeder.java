package com.hamitk.legalmatchplatform.config;

import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.repository.ExpertiseAreaRepository;
import com.hamitk.legalmatchplatform.service.GeminiAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class ExpertiseAreaSeeder implements CommandLineRunner {

    private final ExpertiseAreaRepository expertiseAreaRepository;

    @Override
    public void run(String... args) {
        int addedCount = 0;
        for (String areaName : GeminiAiService.ALLOWED_CATEGORIES) {
            if (expertiseAreaRepository.findByNameIgnoreCase(areaName).isEmpty()) {
                expertiseAreaRepository.save(ExpertiseArea.builder().name(areaName).build());
                addedCount++;
            }
        }
        if (addedCount > 0) {
            log.info("Eksik olan {} adet sabit uzmanlık alanı veritabanına eklendi.", addedCount);
        }
    }
}
