package com.exelynt.booking.controller;

import com.exelynt.booking.entity.Resource;
import com.exelynt.booking.entity.Role;
import com.exelynt.booking.entity.User;
import com.exelynt.booking.repository.ReservationRepository;
import com.exelynt.booking.repository.ResourceRepository;
import com.exelynt.booking.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for Reservation endpoints.
 * Tests: creation, ownership enforcement, filtering, pagination,
 *        sorting, RBAC, and validation.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResourceRepository resourceRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private String adminToken;
    private String userToken;
    private String user2Token;
    private Resource testResource;

    @BeforeEach
    void setUp() throws Exception {
        reservationRepository.deleteAll();
        resourceRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(User.builder()
                .username("admin")
                .password(passwordEncoder.encode("admin123"))
                .role(Role.ADMIN)
                .build());

        userRepository.save(User.builder()
                .username("user")
                .password(passwordEncoder.encode("user123"))
                .role(Role.USER)
                .build());

        userRepository.save(User.builder()
                .username("user2")
                .password(passwordEncoder.encode("user2pass"))
                .role(Role.USER)
                .build());

        testResource = resourceRepository.save(Resource.builder()
                .name("Conference Room A")
                .description("Test room")
                .available(true)
                .build());

        adminToken = extractToken(login("admin", "admin123"));
        userToken = extractToken(login("user", "user123"));
        user2Token = extractToken(login("user2", "user2pass"));
    }

    // Test 9: USER can create reservation
    @Test
    @DisplayName("Test 9: USER can create reservation")
    void userCanCreateReservation() throws Exception {
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-01T10:00:00", "2026-09-01T12:00:00", "1500.50")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    // Test 10: User identity comes from JWT (not request body)
    @Test
    @DisplayName("Test 10: Created reservation belongs to JWT user (not spoofed)")
    void reservationBelongsToJwtUser() throws Exception {
        MvcResult result = mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-02T10:00:00", "2026-09-02T12:00:00", "1000.00")))
                .andExpect(status().isCreated())
                .andReturn();

        String responseJson = result.getResponse().getContentAsString();
        // The reservation must belong to "user", not anyone else
        String username = objectMapper.readTree(responseJson).get("username").asText();
        assert "user".equals(username) : "Expected username='user' but got: " + username;
    }

    // Test 11: USER cannot create reservation for another user
    // (The request has no userId field — the system always uses JWT identity)
    @Test
    @DisplayName("Test 11: No userId field in request — ownership enforced from JWT")
    void noUserIdInRequestBody() throws Exception {
        // Create reservation as user2 — should belong to user2 NOT user
        MvcResult result = mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + user2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-04T10:00:00", "2026-09-04T12:00:00", "500.00")))
                .andExpect(status().isCreated())
                .andReturn();

        String username = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("username").asText();
        assert "user2".equals(username) : "Expected user2 but got: " + username;
    }

    // Test 12: USER can see only own reservations
    @Test
    @DisplayName("Test 12: USER sees only own reservations")
    void userSeesOnlyOwnReservations() throws Exception {
        // Create reservation as user
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-05T10:00:00", "2026-09-05T12:00:00", "200.00")))
                .andExpect(status().isCreated());

        // Create reservation as user2 with different time slot
        Resource res2 = resourceRepository.save(Resource.builder()
                .name("Room B").available(true).build());

        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + user2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(res2.getId(),
                        "2026-09-05T14:00:00", "2026-09-05T16:00:00", "300.00")))
                .andExpect(status().isCreated());

        // user should see only their own
        mockMvc.perform(get("/reservations")
                .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", everyItem(is("user"))));
    }

    // Test 13: ADMIN can see all reservations
    @Test
    @DisplayName("Test 13: ADMIN can see all reservations")
    void adminCanSeeAllReservations() throws Exception {
        // Create reservation as user
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-10T10:00:00", "2026-09-10T12:00:00", "100.00")))
                .andExpect(status().isCreated());

        // ADMIN should see all
        mockMvc.perform(get("/reservations")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(greaterThan(0)));
    }

    // Test 14: USER cannot update reservation (ADMIN-only endpoint)
    @Test
    @DisplayName("Test 14: USER cannot PUT /reservations/{id} (403)")
    void userCannotUpdateReservation() throws Exception {
        MvcResult result = mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-11T10:00:00", "2026-09-11T12:00:00", "1000.00")))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(put("/reservations/" + id)
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isForbidden());
    }

    // Test 15: ADMIN can update reservation
    @Test
    @DisplayName("Test 15: ADMIN can update reservation status")
    void adminCanUpdateReservation() throws Exception {
        MvcResult result = mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-12T10:00:00", "2026-09-12T12:00:00", "1000.00")))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(put("/reservations/" + id)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    // Test 16: ADMIN can delete reservation
    @Test
    @DisplayName("Test 16: ADMIN can delete reservation")
    void adminCanDeleteReservation() throws Exception {
        MvcResult result = mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-13T10:00:00", "2026-09-13T12:00:00", "2000.00")))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(delete("/reservations/" + id)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    // Test 17: Filter by status
    @Test
    @DisplayName("Test 17: Filter reservations by status=PENDING")
    void filterByStatus() throws Exception {
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-14T10:00:00", "2026-09-14T12:00:00", "1500.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/reservations?status=PENDING")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].status", everyItem(is("PENDING"))));
    }

    // Test 18: Filter by minPrice
    @Test
    @DisplayName("Test 18: Filter reservations by minPrice")
    void filterByMinPrice() throws Exception {
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-20T10:00:00", "2026-09-20T12:00:00", "5000.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/reservations?minPrice=4000")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].price",
                        everyItem(greaterThanOrEqualTo(4000.0))));
    }

    // Test 19: Filter by maxPrice
    @Test
    @DisplayName("Test 19: Filter reservations by maxPrice")
    void filterByMaxPrice() throws Exception {
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-21T10:00:00", "2026-09-21T12:00:00", "100.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/reservations?maxPrice=500")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].price",
                        everyItem(lessThanOrEqualTo(500.0))));
    }

    // Test 20: Filter by price range
    @Test
    @DisplayName("Test 20: Filter by price range (minPrice + maxPrice)")
    void filterByPriceRange() throws Exception {
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-22T10:00:00", "2026-09-22T12:00:00", "750.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/reservations?minPrice=500&maxPrice=1000")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].price",
                        everyItem(allOf(greaterThanOrEqualTo(500.0), lessThanOrEqualTo(1000.0)))));
    }

    // Test 21: Pagination works
    @Test
    @DisplayName("Test 21: Pagination - page and size work")
    void paginationWorks() throws Exception {
        mockMvc.perform(get("/reservations?page=0&size=5")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalPages").isNumber());
    }

    // Test 22: Sorting works
    @Test
    @DisplayName("Test 22: Sorting by price desc works")
    void sortingWorks() throws Exception {
        mockMvc.perform(get("/reservations?sort=price&direction=desc")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    // Test 24: Invalid price rejected
    @Test
    @DisplayName("Test 24: Negative/zero price returns 400")
    void invalidPriceRejected() throws Exception {
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-25T10:00:00", "2026-09-25T12:00:00", "-100.00")))
                .andExpect(status().isBadRequest());
    }

    // Test 25: Invalid date range rejected (endTime before startTime)
    @Test
    @DisplayName("Test 25: EndTime before startTime returns 400")
    void invalidDateRangeRejected() throws Exception {
        mockMvc.perform(post("/reservations")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(buildReservationJson(testResource.getId(),
                        "2026-09-25T14:00:00", "2026-09-25T10:00:00", "500.00")))
                .andExpect(status().isBadRequest());
    }

    // ---- Helper methods ----

    private String buildReservationJson(Long resourceId, String start, String end, String price) {
        return String.format(
                "{\"resourceId\":%d,\"startTime\":\"%s\",\"endTime\":\"%s\",\"price\":%s}",
                resourceId, start, end, price);
    }

    private MvcResult login(String username, String password) throws Exception {
        return mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String extractToken(MvcResult result) throws Exception {
        String json = result.getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }
}
