package com.hamitk.legalmatchplatform.entity;

import com.hamitk.legalmatchplatform.enums.UserRole;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    // Sadece Avukatlar için Liyakat Puanı ve Baro Sicil No (Client'larda null kalabilir)
    private Double meritScore = 0.0;
    private String barRegistrationNumber;

    // Uzmanlık alanları (Sadece Avukatlar için) - ManyToMany İlişki
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "lawyer_expertises",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "expertise_id")
    )
    private Set<ExpertiseArea> expertiseAreas = new HashSet<>();

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
