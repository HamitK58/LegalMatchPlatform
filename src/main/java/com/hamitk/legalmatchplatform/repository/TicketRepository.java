package com.hamitk.legalmatchplatform.repository;

import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.entity.Ticket;
import com.hamitk.legalmatchplatform.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // Vatandaşın kendi açtığı talepleri listelemesi için
    List<Ticket> findByClientIdOrderByCreatedAtDesc(Long clientId);

    // AKILLI EŞLEŞTİRME SORGUSU: Durumu OPEN olan ve avukatın uzmanlık alanlarından birine giren talepleri getirir
    List<Ticket> findByStatusAndExpertiseAreaInOrderByCreatedAtDesc(
            TicketStatus status,
            Collection<ExpertiseArea> expertiseAreas
    );

    // Avukatın üstlendiği davaları listelemesi için
    List<Ticket> findByAssignedLawyerIdOrderByCreatedAtDesc(Long lawyerId);
}