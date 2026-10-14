package com.hamitk.legalmatchplatform.repository;

import com.hamitk.legalmatchplatform.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    // Vatandaşın kendi açtığı talepleri listelemesi için
    List<Ticket> findByClientIdOrderByCreatedAtDesc(Long clientId);
}