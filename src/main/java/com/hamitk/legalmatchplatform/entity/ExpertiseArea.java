package com.hamitk.legalmatchplatform.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "expertise_areas")
@Data
@NoArgsConstructor
public class ExpertiseArea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name; // Örn: "Bilişim Hukuku", "Aile Hukuku"
}