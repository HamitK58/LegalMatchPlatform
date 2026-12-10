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
import com.hamitk.legalmatchplatform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final ExpertiseAreaRepository expertiseAreaRepository;
    private final UserRepository userRepository;
    private final GeminiAiService geminiAiService;

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request, User currentUser) {
        AiAnalysisResponse aiResult = geminiAiService.analyzeLegalIssue(request.getDescription());

        ExpertiseArea expertiseArea = expertiseAreaRepository
                .findByNameIgnoreCase(aiResult.getCategory().trim())
                .orElseGet(() -> expertiseAreaRepository.save(
                        ExpertiseArea.builder()
                                .name(aiResult.getCategory().trim())
                                .build()
                ));

        Ticket ticket = Ticket.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .aiSummary(aiResult.getSummary())
                .status(TicketStatus.OPEN)
                .client(currentUser)
                .expertiseArea(expertiseArea)
                .build();

        Ticket savedTicket = ticketRepository.save(ticket);
        return mapToResponse(savedTicket);
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getMyTickets(User currentUser) {
        return ticketRepository.findByClientIdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private User requireVerifiedLawyer(User currentLawyer) {
        if (currentLawyer == null) {
            throw new AccessDeniedException("Kimlik doğrulaması gerekli.");
        }
        User lawyer = userRepository.findById(currentLawyer.getId())
                .orElse(currentLawyer);
        if (!Boolean.TRUE.equals(lawyer.getVerified())) {
            throw new AccessDeniedException("Avukat hesabınız henüz doğrulanmamış.");
        }
        return lawyer;
    }

    // 1. AVUKAT UZMANLIK ALANLARINI GÜNCELLEME
    @Transactional
    public Set<String> updateLawyerExpertises(Set<String> expertiseNames, User currentLawyer) {
        requireVerifiedLawyer(currentLawyer);
        User lawyer = userRepository.findById(currentLawyer.getId())
                .orElseThrow(() -> new RuntimeException("Avukat bulunamadı"));

        Set<ExpertiseArea> areas = new HashSet<>();
        for (String name : expertiseNames) {
            ExpertiseArea area = expertiseAreaRepository.findByNameIgnoreCase(name.trim())
                    .orElseGet(() -> expertiseAreaRepository.save(
                            ExpertiseArea.builder().name(name.trim()).build()
                    ));
            areas.add(area);
        }

        lawyer.setExpertiseAreas(areas);
        userRepository.save(lawyer);

        return areas.stream().map(ExpertiseArea::getName).collect(java.util.stream.Collectors.toSet());
    }

    // 2. AVUKATIN UZMANLIĞINA UYGUN AÇIK TALEPLERİ (HAVUZU) GETİRME
    @Transactional(readOnly = true)
    public List<TicketResponse> getMatchingTicketsForLawyer(User currentLawyer) {
        requireVerifiedLawyer(currentLawyer);
        User lawyer = userRepository.findById(currentLawyer.getId())
                .orElseThrow(() -> new RuntimeException("Avukat bulunamadı"));

        Set<ExpertiseArea> expertises = lawyer.getExpertiseAreas();
        if (expertises == null || expertises.isEmpty()) {
            return Collections.emptyList();
        }

        return ticketRepository
                .findByStatusAndExpertiseAreaInOrderByCreatedAtDesc(TicketStatus.OPEN, expertises)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // 3. AVUKATIN TALEBİ ÜSTLENMESİ (ACCEPT TICKET)
    @Transactional
    public TicketResponse acceptTicket(Long ticketId, User currentLawyer) {
        requireVerifiedLawyer(currentLawyer);
        User lawyer = userRepository.findById(currentLawyer.getId())
                .orElseThrow(() -> new RuntimeException("Avukat bulunamadı"));

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Talep bulunamadı"));

        if (ticket.getStatus() != TicketStatus.OPEN) {
            throw new RuntimeException("Bu talep zaten başka bir avukat tarafından üstlenilmiş veya kapatılmış.");
        }

        if (!lawyer.getExpertiseAreas().contains(ticket.getExpertiseArea())) {
            throw new RuntimeException("Bu talep uzmanlık alanlarınızla eşleşmiyor.");
        }

        ticket.setAssignedLawyer(lawyer);
        // Not: TicketStatus enum'ında IN_PROGRESS yerine ASSIGNED veya MATCHED varsa onu seç
        ticket.setStatus(TicketStatus.IN_PROGRESS);

        Ticket updatedTicket = ticketRepository.save(ticket);
        return mapToResponse(updatedTicket);
    }
    // 4. AVUKATIN KENDİ ÜSTLENDİĞİ DAVALARI GÖRMESİ
    @Transactional(readOnly = true)
    public List<TicketResponse> getMyAssignedTickets(User currentLawyer) {
        requireVerifiedLawyer(currentLawyer);
        return ticketRepository.findByAssignedLawyerIdOrderByCreatedAtDesc(currentLawyer.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // 5. AVUKATIN DAVAYI SONUÇLANDIRIP KAPATMASI
    @Transactional
    public TicketResponse closeTicket(Long ticketId, User currentLawyer) {
        requireVerifiedLawyer(currentLawyer);
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Talep bulunamadı."));

        // BOLA Koruması: Bu davayı kapatmaya çalışan avukat, gerçekten davanın atandığı avukat mı?
        if (ticket.getAssignedLawyer() == null || !ticket.getAssignedLawyer().getId().equals(currentLawyer.getId())) {
            throw new RuntimeException("Bu davayı kapatma yetkiniz yok. Dava size atanmamış.");
        }

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new RuntimeException("Bu dava zaten daha önceden kapatılmış.");
        }

        ticket.setStatus(TicketStatus.CLOSED);
        Ticket updatedTicket = ticketRepository.save(ticket);
        return mapToResponse(updatedTicket);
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
                .assignedLawyerFullName(ticket.getAssignedLawyer() != null
                        ? ticket.getAssignedLawyer().getFirstName() + " " + ticket.getAssignedLawyer().getLastName()
                        : null)
                .createdAt(ticket.getCreatedAt())
                .build();
    }
}