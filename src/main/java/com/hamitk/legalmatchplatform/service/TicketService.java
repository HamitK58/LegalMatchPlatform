package com.hamitk.legalmatchplatform.service;

import com.hamitk.legalmatchplatform.dto.AiAnalysisResponse;
import com.hamitk.legalmatchplatform.dto.CreateTicketRequest;
import com.hamitk.legalmatchplatform.dto.TicketResponse;
import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.entity.Ticket;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.TicketStatus;
import com.hamitk.legalmatchplatform.repository.ExpertiseAreaRepository;
import com.hamitk.legalmatchplatform.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final ExpertiseAreaRepository expertiseAreaRepository;
    private final GeminiAiService geminiAiService;

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request, User currentUser) {
        // 1. Vatandaşın açıklamasını Gemini AI'a gönderip kategori ve hukuki özet alıyoruz
        AiAnalysisResponse aiResult = geminiAiService.analyzeLegalIssue(request.getDescription());

        // 2. AI'ın belirlediği uzmanlık alanı DB'de var mı kontrol et, yoksa yeni oluştur
        ExpertiseArea expertiseArea = expertiseAreaRepository
                .findByNameIgnoreCase(aiResult.getCategory().trim())
                .orElseGet(() -> expertiseAreaRepository.save(
                        ExpertiseArea.builder()
                                .name(aiResult.getCategory().trim())
                                .build()
                ));

        // 3. Ticket nesnesini oluştur ve veritabanına kaydet
        Ticket ticket = Ticket.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .aiSummary(aiResult.getSummary())
                .status(TicketStatus.OPEN)
                .client(currentUser)
                .expertiseArea(expertiseArea)
                .build();

        Ticket savedTicket = ticketRepository.save(ticket);

        // 4. Entity'yi güvenli DTO formatına çevirerek döndür
        return mapToResponse(savedTicket);
    }

    public List<TicketResponse> getMyTickets(User currentUser) {
        return ticketRepository.findByClientIdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private TicketResponse mapToResponse(Ticket ticket) {
        return TicketResponse.builder()
                .id(ticket.getId())
                .title(ticket.getTitle())
                .description(ticket.getDescription())
                .aiSummary(ticket.getAiSummary())
                .categoryName(ticket.getExpertiseArea() != null ? ticket.getExpertiseArea().getName() : null)
                .status(ticket.getStatus())
                .clientFullName(ticket.getClient().getFirstName() + " " + ticket.getClient().getLastName())
                .createdAt(ticket.getCreatedAt())
                .build();
    }
}