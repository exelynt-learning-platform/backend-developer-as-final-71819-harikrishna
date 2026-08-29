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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for Resource endpoints.
 * Tests: authorization rules, CRUD operations, validation, 404 handling.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ResourceControllerTest {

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

    @BeforeEach
    void setUp() throws Exception {
        // Delete in correct FK order: reservations -> resources -> users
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

        adminToken = extractToken(login("admin", "admin123"));
        userToken = extractToken(login("user", "user123"));
    }

    // Test 4: USER can GET resources
    @Test
    @DisplayName("Test 4: USER can GET /resources")
    void userCanGetResources() throws Exception {
        mockMvc.perform(get("/resources")
                .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());
    }

    // Test 5: USER cannot POST resource
    @Test
    @DisplayName("Test 5: USER cannot POST /resources (403)")
    void userCannotPostResource() throws Exception {
        mockMvc.perform(post("/resources")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("name", "Room X", "available", true))))
                .andExpect(status().isForbidden());
    }

    // Test 6: ADMIN can POST resource
    @Test
    @DisplayName("Test 6: ADMIN can POST /resources (201)")
    void adminCanPostResource() throws Exception {
        mockMvc.perform(post("/resources")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("name", "Conference Room A", "description", "Test room", "available", true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Conference Room A"));
    }

    // Test 7: USER cannot DELETE resource
    @Test
    @DisplayName("Test 7: USER cannot DELETE /resources/{id} (403)")
    void userCannotDeleteResource() throws Exception {
        Resource resource = resourceRepository.save(Resource.builder()
                .name("Test Room")
                .available(true)
                .build());

        mockMvc.perform(delete("/resources/" + resource.getId())
                .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    // Test 8: ADMIN can DELETE resource
    @Test
    @DisplayName("Test 8: ADMIN can DELETE /resources/{id} (204)")
    void adminCanDeleteResource() throws Exception {
        Resource resource = resourceRepository.save(Resource.builder()
                .name("Test Room")
                .available(true)
                .build());

        mockMvc.perform(delete("/resources/" + resource.getId())
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    // Test 23: Invalid resource name rejected
    @Test
    @DisplayName("Test 23: Blank resource name returns 400")
    void blankResourceNameRejected() throws Exception {
        mockMvc.perform(post("/resources")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("name", "", "available", true))))
                .andExpect(status().isBadRequest());
    }

    // Test 26: Missing resource returns 404
    @Test
    @DisplayName("Test 26: Non-existent resource returns 404")
    void nonExistentResourceReturns404() throws Exception {
        mockMvc.perform(get("/resources/99999")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    // Test 28: Insufficient role returns 403
    @Test
    @DisplayName("Test 28: USER PUT returns 403")
    void insufficientRoleReturns403() throws Exception {
        Resource resource = resourceRepository.save(Resource.builder()
                .name("Test Room")
                .available(true)
                .build());

        mockMvc.perform(put("/resources/" + resource.getId())
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("name", "Changed", "available", true))))
                .andExpect(status().isForbidden());
    }

    // ---- Helper methods ----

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
