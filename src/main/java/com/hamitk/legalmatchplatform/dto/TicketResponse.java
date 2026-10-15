package com.hamitk.legalmatchplatform.dto;

import com.hamitk.legalmatchplatform.enums.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TicketResponse {
    private Long id;
    private String title;
    private String description;
    private String aiSummary;
    private String categoryName;
    private TicketStatus status;
    private String clientFullName;
    private String assignedLawyerFullName;
    private LocalDateTime createdAt;
}