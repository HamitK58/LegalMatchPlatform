package com.hamitk.legalmatchplatform.entity;

import com.hamitk.legalmatchplatform.enums.TicketStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String description; // Vatandaşın sorunu anlattığı metin

    @Column(length = 200)
    private String aiSummary; // AI'ın çıkardığı tek cümlelik özet

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.OPEN;

    // Sorunu oluşturan vatandaş (Client)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    // Eşleşen avukat (Lawyer) - Başlangıçta null olabilir
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lawyer_id")
    private User lawyer;

    // AI'ın atadığı ilgili hukuk dalı/kategori
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expertise_area_id")
    private ExpertiseArea category;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}