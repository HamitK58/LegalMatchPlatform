package com.hamitk.legalmatchplatform.security;

import com.hamitk.legalmatchplatform.entity.ExpertiseArea;
import com.hamitk.legalmatchplatform.entity.Ticket;
import com.hamitk.legalmatchplatform.entity.User;
import com.hamitk.legalmatchplatform.enums.TicketStatus;
import com.hamitk.legalmatchplatform.enums.UserRole;
import com.hamitk.legalmatchplatform.repository.ExpertiseAreaRepository;
import com.hamitk.legalmatchplatform.repository.TicketRepository;
import com.hamitk.legalmatchplatform.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAndValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private ExpertiseAreaRepository expertiseAreaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User clientUser;
    private User verifiedLawyer;
    private User unverifiedLawyer;
    private ExpertiseArea isHukuku;

    @BeforeEach
    void setUp() {
        ticketRepository.deleteAll();
        userRepository.deleteAll();

        isHukuku = expertiseAreaRepository.findByNameIgnoreCase("İş Hukuku")
                .orElseGet(() -> expertiseAreaRepository.save(ExpertiseArea.builder().name("İş Hukuku").build()));

        String suffix = UUID.randomUUID().toString().substring(0, 6);

        clientUser = userRepository.save(User.builder()
                .firstName("Müvekkil")
                .lastName("Test")
                .email("client." + suffix + "@test.com")
                .password(passwordEncoder.encode("StrongPass123"))
                .role(UserRole.ROLE_CLIENT)
                .verified(true)
                .build());

        verifiedLawyer = userRepository.save(User.builder()
                .firstName("Doğrulanmış")
                .lastName("Avukat")
                .email("lawyer." + suffix + "@test.com")
                .password(passwordEncoder.encode("StrongPass123"))
                .role(UserRole.ROLE_LAWYER)
                .barRegistrationNumber("34-10001")
                .verified(true)
                .expertiseAreas(Set.of(isHukuku))
                .build());

        unverifiedLawyer = userRepository.save(User.builder()
                .firstName("Onaysız")
                .lastName("Avukat")
                .email("pending." + suffix + "@test.com")
                .password(passwordEncoder.encode("StrongPass123"))
                .role(UserRole.ROLE_LAWYER)
                .barRegistrationNumber("34-10002")
                .verified(false)
                .expertiseAreas(Set.of(isHukuku))
                .build());
    }

    @Test
    void unauthenticatedApiRequest_ShouldReturn401Json() throws Exception {
        mockMvc.perform(get("/api/v1/tickets/my-tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void invalidTokenApiRequest_ShouldReturn401Json() throws Exception {
        mockMvc.perform(get("/api/v1/tickets/my-tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void unauthenticatedDashboardPageRequest_ShouldRedirectToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void lawyerCreatingClientTicket_ShouldReturn403Forbidden() throws Exception {
        String lawyerToken = jwtService.generateToken(verifiedLawyer);

        String payload = """
                {
                  "title": "Avukatın Açtığı Talep",
                  "description": "Avukat rolüyle vatandaş uç noktasından talep açma denemesi."
                }
                """;

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + lawyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void clientAccessingLawyerEndpoint_ShouldReturn403Forbidden() throws Exception {
        String clientToken = jwtService.generateToken(clientUser);

        mockMvc.perform(get("/api/v1/lawyers/matching-tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clientToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unverifiedLawyerAccessingLawyerPool_ShouldReturn403Forbidden() throws Exception {
        String pendingToken = jwtService.generateToken(unverifiedLawyer);

        mockMvc.perform(get("/api/v1/lawyers/matching-tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pendingToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message", containsString("doğrulanmamış")));
    }

    @Test
    void registerAndUsersMe_ShouldSetHttpOnlyCookieAndSecurityHeaders() throws Exception {
        String payload = """
                {
                  "firstName": "Yeni",
                  "lastName": "Vatandaş",
                  "email": "yeni.vatandas@test.com",
                  "password": "StrongPassword123",
                  "role": "ROLE_CLIENT"
                }
                """;

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("jwt_token="),
                        containsString("HttpOnly"),
                        containsString("SameSite=Strict")
                )))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andReturn();

        String clientToken = jwtService.generateToken(
                userRepository.findByEmail("yeni.vatandas@test.com").orElseThrow()
        );

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("yeni.vatandas@test.com"))
                .andExpect(jsonPath("$.role").value("ROLE_CLIENT"))
                .andExpect(jsonPath("$.verified").value(true));
    }

    @Test
    void invalidDtoRequests_ShouldReturn400WithValidationErrorsAndNoInternalLeaks() throws Exception {
        String badRegister = """
                {
                  "firstName": "",
                  "lastName": "",
                  "email": "bozuk-eposta",
                  "password": "123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badRegister))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.firstName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists())
                .andExpect(jsonPath("$.validationErrors.role").exists())
                .andExpect(content().string(not(containsString("insert into"))))
                .andExpect(content().string(not(containsString("com.hamitk"))));

        String clientToken = jwtService.generateToken(clientUser);
        String badTicket = """
                {
                  "title": "",
                  "description": "kısa"
                }
                """;

        mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badTicket))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.description").exists());
    }

    @Test
    void malformedJsonOrInvalidEnum_ShouldReturn400WithoutLeakingClassNames() throws Exception {
        mockMvc.perform(post("/api/v1/auth/authenticate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bozuk-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(content().string(not(containsString("tools.jackson"))))
                .andExpect(content().string(not(containsString("Unexpected character"))));

        String invalidRoleJson = """
                {
                  "firstName": "Admin",
                  "lastName": "Deneme",
                  "email": "admin@test.com",
                  "password": "StrongPassword123",
                  "role": "ROLE_ADMIN"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRoleJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(content().string(not(containsString("com.hamitk.legalmatchplatform"))));
    }

    @Test
    void concurrentAcceptTicket_ShouldAllowOnlyOneWinnerAndReturn409ForOthers() throws Exception {
        User secondVerifiedLawyer = userRepository.save(User.builder()
                .firstName("İkinci")
                .lastName("Avukat")
                .email("lawyer2." + UUID.randomUUID().toString().substring(0, 6) + "@test.com")
                .password(passwordEncoder.encode("StrongPass123"))
                .role(UserRole.ROLE_LAWYER)
                .barRegistrationNumber("34-20002")
                .verified(true)
                .expertiseAreas(Set.of(isHukuku))
                .build());

        Ticket openTicket = ticketRepository.save(Ticket.builder()
                .title("Eşzamanlılık Test Talebi")
                .description("İki avukat aynı anda üstlenmeye çalıştığında yalnızca biri kazanmalıdır.")
                .aiSummary("İş hukuku özeti")
                .status(TicketStatus.OPEN)
                .client(clientUser)
                .expertiseArea(isHukuku)
                .build());

        String token1 = jwtService.generateToken(verifiedLawyer);
        String token2 = jwtService.generateToken(secondVerifiedLawyer);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Callable<Integer>> tasks = List.of(
                    () -> mockMvc.perform(post("/api/v1/lawyers/tickets/" + openTicket.getId() + "/accept")
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                            .andReturn().getResponse().getStatus(),
                    () -> mockMvc.perform(post("/api/v1/lawyers/tickets/" + openTicket.getId() + "/accept")
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2))
                            .andReturn().getResponse().getStatus()
            );

            List<Future<Integer>> futures = pool.invokeAll(tasks);
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }

            long okCount = statuses.stream().filter(s -> s == 200).count();
            long conflictCount = statuses.stream().filter(s -> s == 409).count();

            assertEquals(1L, okCount, "Yalnızca 1 avukat 200 OK almalıdır: " + statuses);
            assertEquals(1L, conflictCount, "Diğer avukat 409 Conflict almalıdır: " + statuses);
        } finally {
            pool.shutdownNow();
        }
    }
}
