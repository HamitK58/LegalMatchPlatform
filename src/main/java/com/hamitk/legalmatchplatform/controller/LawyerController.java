package com.hamitk.legalmatchplatform.controller;

import com.hamitk.legalmatchplatform.dto.ExpertiseUpdateRequest;
import com.hamitk.legalmatchplatform.dto.TicketResponse;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/lawyers")
@RequiredArgsConstructor
// BFLA KORUMASI: Bu controller içindeki uç noktalara SADECE ROLE_LAWYER rolündekiler erişebilir!
@PreAuthorize("hasAuthority('ROLE_LAWYER')")
public class LawyerController {

    private final TicketService ticketService;

    // 1. Avukatın uzmanlık alanlarını belirlemesi (Örn: ["İş Hukuku", "Ceza Hukuku"])
    @PutMapping("/expertises")
    public ResponseEntity<Set<String>> updateExpertises(
            @RequestBody ExpertiseUpdateRequest request,
            @AuthenticationPrincipal User currentLawyer
    ) {
        return ResponseEntity.ok(ticketService.updateLawyerExpertises(request.getExpertiseNames(), currentLawyer));
    }

    // 2. Avukatın uzmanlığıyla eşleşen açık (OPEN) talepleri görmesi
    @GetMapping("/matching-tickets")
    public ResponseEntity<List<TicketResponse>> getMatchingTickets(
            @AuthenticationPrincipal User currentLawyer
    ) {
        return ResponseEntity.ok(ticketService.getMatchingTicketsForLawyer(currentLawyer));
    }

    // 3. Avukatın havuzdaki bir talebi kabul etmesi
    @PostMapping("/tickets/{ticketId}/accept")
    public ResponseEntity<TicketResponse> acceptTicket(
            @PathVariable Long ticketId,
            @AuthenticationPrincipal User currentLawyer
    ) {
        return ResponseEntity.ok(ticketService.acceptTicket(ticketId, currentLawyer));
    }
}