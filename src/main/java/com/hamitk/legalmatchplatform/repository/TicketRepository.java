package com.hamitk.legalmatchplatform.repository;

import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.entity.Ticket;
import com.hamitk.legalmatchplatform.enums.TicketStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Override
    @EntityGraph(attributePaths = {"client", "expertiseArea", "assignedLawyer"})
    Optional<Ticket> findById(Long id);

    // Vatandaşın kendi açtığı talepleri listelemesi için (N+1 önlemli)
    @EntityGraph(attributePaths = {"client", "expertiseArea", "assignedLawyer"})
    List<Ticket> findByClientIdOrderByCreatedAtDesc(Long clientId);

    // AKILLI EŞLEŞTİRME SORGUSU: Durumu OPEN olan ve avukatın uzmanlık alanlarından birine giren talepleri getirir
    @EntityGraph(attributePaths = {"client", "expertiseArea", "assignedLawyer"})
    List<Ticket> findByStatusAndExpertiseAreaInOrderByCreatedAtDesc(
            TicketStatus status,
            Collection<ExpertiseArea> expertiseAreas
    );

    // Avukatın üstlendiği davaları listelemesi için (N+1 önlemli)
    @EntityGraph(attributePaths = {"client", "expertiseArea", "assignedLawyer"})
    List<Ticket> findByAssignedLawyerIdOrderByCreatedAtDesc(Long lawyerId);
}
