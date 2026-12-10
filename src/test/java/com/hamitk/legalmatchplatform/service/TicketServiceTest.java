package com.hamitk.legalmatchplatform.service;

import com.hamitk.legalmatchplatform.dto.AiAnalysisResponse;
import com.hamitk.legalmatchplatform.dto.CreateTicketRequest;
import com.hamitk.legalmatchplatform.dto.TicketResponse;
import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.entity.Ticket;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.TicketStatus;
import com.hamitk.legalmatchplatform.enums.UserRole;
import com.hamitk.legalmatchplatform.exception.ConflictException;
import com.hamitk.legalmatchplatform.exception.ForbiddenOperationException;
import com.hamitk.legalmatchplatform.exception.ResourceNotFoundException;
import com.hamitk.legalmatchplatform.repository.ExpertiseAreaRepository;
import com.hamitk.legalmatchplatform.repository.TicketRepository;
import com.hamitk.legalmatchplatform.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private ExpertiseAreaRepository expertiseAreaRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GeminiAiService geminiAiService;

    @InjectMocks
    private TicketService ticketService;

    private User mockClient;
    private User mockLawyer;
    private User otherLawyer;
    private User unverifiedLawyer;
    private ExpertiseArea mockExpertise;
    private Ticket mockTicket;

    @BeforeEach
    void setUp() {
        mockClient = User.builder()
                .id(1L)
                .firstName("Hamit")
                .lastName("K.")
                .role(UserRole.ROLE_CLIENT)
                .verified(true)
                .build();

        mockExpertise = ExpertiseArea.builder()
                .id(100L)
                .name("İş Hukuku")
                .build();

        mockLawyer = User.builder()
                .id(2L)
                .firstName("Avukat")
                .lastName("Bir")
                .role(UserRole.ROLE_LAWYER)
                .verified(true)
                .expertiseAreas(new HashSet<>(Set.of(mockExpertise)))
                .build();

        otherLawyer = User.builder()
                .id(3L)
                .firstName("Avukat")
                .lastName("İki")
                .role(UserRole.ROLE_LAWYER)
                .verified(true)
                .expertiseAreas(new HashSet<>(Set.of(mockExpertise)))
                .build();

        unverifiedLawyer = User.builder()
                .id(4L)
                .firstName("Onaysız")
                .lastName("Avukat")
                .role(UserRole.ROLE_LAWYER)
                .verified(false)
                .expertiseAreas(new HashSet<>(Set.of(mockExpertise)))
                .build();

        mockTicket = Ticket.builder()
                .id(10L)
                .title("Tazminat Davası")
                .description("İşten haksız çıkarıldım, tazminatımı alamadım.")
                .status(TicketStatus.OPEN)
                .client(mockClient)
                .expertiseArea(mockExpertise)
                .build();
    }

    @Test
    void createTicket_ShouldReturnTicketResponse_WhenAiAnalyzesSuccessfully() {
        CreateTicketRequest request = new CreateTicketRequest("Başlık", "İşten çıkarıldım...");
        AiAnalysisResponse aiResponse = new AiAnalysisResponse("İş Hukuku", "Kıdem davası özet");

        when(geminiAiService.analyzeLegalIssue(anyString())).thenReturn(aiResponse);
        when(expertiseAreaRepository.findByNameIgnoreCase("İş Hukuku")).thenReturn(Optional.of(mockExpertise));
        when(ticketRepository.save(any(Ticket.class))).thenReturn(mockTicket);

        TicketResponse response = ticketService.createTicket(request, mockClient);

        assertNotNull(response);
        assertEquals(TicketStatus.OPEN, response.getStatus());
        verify(geminiAiService, times(1)).analyzeLegalIssue(anyString());
        verify(ticketRepository, times(1)).save(any(Ticket.class));
    }

    @Test
    void createTicket_WhenAiReturnsInventedCategory_ShouldFallbackToGenelHukukWithoutCreatingInventedArea() {
        CreateTicketRequest request = new CreateTicketRequest("Garip Talep", "Uzayda arsa anlaşmazlığı yaşadım.");
        AiAnalysisResponse aiResponse = new AiAnalysisResponse("Uydurma Uzay Hukuku", "Uzay hukuku özeti");
        ExpertiseArea genelHukuk = ExpertiseArea.builder().id(107L).name("Genel Hukuk").build();

        when(geminiAiService.analyzeLegalIssue(anyString())).thenReturn(aiResponse);
        when(expertiseAreaRepository.findByNameIgnoreCase("Genel Hukuk")).thenReturn(Optional.of(genelHukuk));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponse response = ticketService.createTicket(request, mockClient);

        assertEquals("Genel Hukuk", response.getCategoryName());
        verify(expertiseAreaRepository, never()).findByNameIgnoreCase("Uydurma Uzay Hukuku");
        verify(expertiseAreaRepository, never()).save(any(ExpertiseArea.class));
    }

    @Test
    void unverifiedLawyer_ShouldNotAccessPoolOrAcceptTicket() {
        when(userRepository.findById(unverifiedLawyer.getId())).thenReturn(Optional.of(unverifiedLawyer));

        assertThrows(AccessDeniedException.class,
                () -> ticketService.getMatchingTicketsForLawyer(unverifiedLawyer));
        assertThrows(AccessDeniedException.class,
                () -> ticketService.acceptTicket(mockTicket.getId(), unverifiedLawyer));

        verify(ticketRepository, never()).save(any(Ticket.class));
    }

    @Test
    void acceptTicket_ShouldThrowException_WhenLawyerHasNoMatchingExpertise() {
        ExpertiseArea cezaHukuku = ExpertiseArea.builder().id(101L).name("Ceza Hukuku").build();
        Ticket cezaDavasi = Ticket.builder().id(11L).status(TicketStatus.OPEN).client(mockClient).expertiseArea(cezaHukuku).build();

        when(userRepository.findById(mockLawyer.getId())).thenReturn(Optional.of(mockLawyer));
        when(ticketRepository.findById(cezaDavasi.getId())).thenReturn(Optional.of(cezaDavasi));

        ForbiddenOperationException exception = assertThrows(ForbiddenOperationException.class, () -> {
            ticketService.acceptTicket(cezaDavasi.getId(), mockLawyer);
        });

        assertEquals("Bu talep uzmanlık alanlarınızla eşleşmiyor.", exception.getMessage());
        verify(ticketRepository, never()).save(any(Ticket.class));
    }

    @Test
    void closeTicket_ByOtherLawyer_ShouldThrowForbiddenOperationException() {
        Ticket assignedToFirst = Ticket.builder()
                .id(20L)
                .title("İş Davası")
                .status(TicketStatus.IN_PROGRESS)
                .client(mockClient)
                .assignedLawyer(mockLawyer)
                .expertiseArea(mockExpertise)
                .build();

        when(userRepository.findById(otherLawyer.getId())).thenReturn(Optional.of(otherLawyer));
        when(ticketRepository.findById(20L)).thenReturn(Optional.of(assignedToFirst));

        assertThrows(ForbiddenOperationException.class, () -> ticketService.closeTicket(20L, otherLawyer));
        verify(ticketRepository, never()).save(any(Ticket.class));
    }

    @Test
    void closeTicket_AlreadyClosed_ShouldThrowConflictException() {
        Ticket closedTicket = Ticket.builder()
                .id(21L)
                .title("Kapalı Dava")
                .status(TicketStatus.CLOSED)
                .client(mockClient)
                .assignedLawyer(mockLawyer)
                .expertiseArea(mockExpertise)
                .build();

        when(userRepository.findById(mockLawyer.getId())).thenReturn(Optional.of(mockLawyer));
        when(ticketRepository.findById(21L)).thenReturn(Optional.of(closedTicket));

        assertThrows(ConflictException.class, () -> ticketService.closeTicket(21L, mockLawyer));
        verify(ticketRepository, never()).save(any(Ticket.class));
    }

    @Test
    void closeTicket_ValidAssignedLawyer_ShouldSetStatusToClosed() {
        Ticket inProgressTicket = Ticket.builder()
                .id(22L)
                .title("Devam Eden Dava")
                .status(TicketStatus.IN_PROGRESS)
                .client(mockClient)
                .assignedLawyer(mockLawyer)
                .expertiseArea(mockExpertise)
                .build();

        when(userRepository.findById(mockLawyer.getId())).thenReturn(Optional.of(mockLawyer));
        when(ticketRepository.findById(22L)).thenReturn(Optional.of(inProgressTicket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponse response = ticketService.closeTicket(22L, mockLawyer);

        assertEquals(TicketStatus.CLOSED, response.getStatus());
        ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captor.capture());
        assertEquals(TicketStatus.CLOSED, captor.getValue().getStatus());
    }

    @Test
    void updateLawyerExpertises_BlankOrNonExistentExpertise_ShouldBeRejected() {
        when(userRepository.findById(mockLawyer.getId())).thenReturn(Optional.of(mockLawyer));

        assertThrows(IllegalArgumentException.class,
                () -> ticketService.updateLawyerExpertises(Set.of("   "), mockLawyer));

        when(expertiseAreaRepository.findByNameIgnoreCase("Hayali Hukuk")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> ticketService.updateLawyerExpertises(Set.of("Hayali Hukuk"), mockLawyer));

        verify(expertiseAreaRepository, never()).save(any(ExpertiseArea.class));
    }
}
