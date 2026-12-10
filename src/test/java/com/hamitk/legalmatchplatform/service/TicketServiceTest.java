package com.hamitk.legalmatchplatform.service;

import com.hamitk.legalmatchplatform.dto.AiAnalysisResponse;
import com.hamitk.legalmatchplatform.dto.CreateTicketRequest;
import com.hamitk.legalmatchplatform.dto.TicketResponse;
import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.entity.Ticket;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.TicketStatus;
import com.hamitk.legalmatchplatform.exception.ForbiddenOperationException;
import com.hamitk.legalmatchplatform.repository.ExpertiseAreaRepository;
import com.hamitk.legalmatchplatform.repository.TicketRepository;
import com.hamitk.legalmatchplatform.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class) // Mockito altyapısını aktif eder
class TicketServiceTest {

    // Gerçek nesneler yerine sahte (Mock) kopyalarını oluşturuyoruz
    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private ExpertiseAreaRepository expertiseAreaRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GeminiAiService geminiAiService;

    // Sahte nesneleri gerçek servisimizin içine enjekte ediyoruz
    @InjectMocks
    private TicketService ticketService;

    private User mockClient;
    private User mockLawyer;
    private ExpertiseArea mockExpertise;
    private Ticket mockTicket;

    @BeforeEach
    void setUp() {
        // Her testten önce kullanılacak örnek verileri hazırlıyoruz
        mockClient = User.builder().id(1L).firstName("Hamit").build();

        mockExpertise = ExpertiseArea.builder().id(100L).name("İş Hukuku").build();

        mockLawyer = User.builder()
                .id(2L)
                .firstName("Avukat")
                .verified(true)
                .expertiseAreas(Set.of(mockExpertise)) // Avukatın uzmanlığı İş Hukuku
                .build();

        mockTicket = Ticket.builder()
                .id(10L)
                .title("Tazminat Davası")
                .status(TicketStatus.OPEN)
                .client(mockClient)
                .expertiseArea(mockExpertise)
                .build();
    }

    @Test
    void createTicket_ShouldReturnTicketResponse_WhenAiAnalyzesSuccessfully() {
        // 1. GİRDİ (Arrange): Vatandaşın isteği ve AI'ın döneceği sahte cevap
        CreateTicketRequest request = new CreateTicketRequest("Başlık", "İşten çıkarıldım...");
        AiAnalysisResponse aiResponse = new AiAnalysisResponse("İş Hukuku", "Kıdem davası özet");

        // 2. KURAL (Mocking): Gemini çağrılırsa gerçek API'ye gitme, sahte cevabı dön!
        when(geminiAiService.analyzeLegalIssue(anyString())).thenReturn(aiResponse);
        when(expertiseAreaRepository.findByNameIgnoreCase(anyString())).thenReturn(Optional.of(mockExpertise));
        when(ticketRepository.save(any(Ticket.class))).thenReturn(mockTicket);

        // 3. EYLEM (Act): Servisimizi test ediyoruz
        TicketResponse response = ticketService.createTicket(request, mockClient);

        // 4. DOĞRULAMA (Assert): Sonuçlar beklediğimiz gibi mi?
        assertNotNull(response);
        assertEquals(TicketStatus.OPEN, response.getStatus());

        // Gemini API'ye gerçekten 1 kez istek atılmış mı kontrol et (Davranış Testi)
        verify(geminiAiService, times(1)).analyzeLegalIssue(anyString());
        verify(ticketRepository, times(1)).save(any(Ticket.class));
    }

    @Test
    void acceptTicket_ShouldThrowException_WhenLawyerHasNoMatchingExpertise() {
        // 1. GİRDİ: Farklı bir uzmanlık alanı olan dava (Örn: Ceza Hukuku)
        ExpertiseArea cezaHukuku = ExpertiseArea.builder().id(101L).name("Ceza Hukuku").build();
        Ticket cezaDavasi = Ticket.builder().id(11L).status(TicketStatus.OPEN).expertiseArea(cezaHukuku).build();

        // 2. KURAL: Veritabanı çağrıldığında avukatı ve ceza davasını getir
        when(userRepository.findById(mockLawyer.getId())).thenReturn(Optional.of(mockLawyer));
        when(ticketRepository.findById(cezaDavasi.getId())).thenReturn(Optional.of(cezaDavasi));

        // 3. EYLEM & DOĞRULAMA: İş Hukuku avukatı, Ceza davasını almaya kalkarsa HATA fırlatmalı!
        ForbiddenOperationException exception = assertThrows(ForbiddenOperationException.class, () -> {
            ticketService.acceptTicket(cezaDavasi.getId(), mockLawyer);
        });

        // 4. DOĞRULAMA: Fırlatılan hatanın mesajı bizim yazdığımız mesaj mı?
        assertEquals("Bu talep uzmanlık alanlarınızla eşleşmiyor.", exception.getMessage());

        // Bu işlemde veritabanına ASLA kayıt atılmamalı!
        verify(ticketRepository, never()).save(any(Ticket.class));
    }
}