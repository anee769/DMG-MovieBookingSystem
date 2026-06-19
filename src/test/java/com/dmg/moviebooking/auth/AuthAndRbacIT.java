package com.dmg.moviebooking.auth;

import com.dmg.moviebooking.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AuthAndRbacIT extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    private String registerCustomerAndGetToken(String email) throws Exception {
        String body = """
                {"email":"%s","password":"password123","fullName":"Test"}
                """.formatted(email);
        String response = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(response);
        return node.get("token").asText();
    }

    @Test
    void protectedEndpointRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/catalog/cities")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedCustomerCanBrowse() throws Exception {
        String token = registerCustomerAndGetToken("browse@test.com");
        mvc.perform(get("/api/catalog/cities").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotAccessAdminEndpoints() throws Exception {
        String token = registerCustomerAndGetToken("notadmin@test.com");
        String body = """
                {"name":"Bengaluru","state":"KA"}
                """;
        mvc.perform(post("/api/admin/catalog/cities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedCustomerOnAdminGetIsForbiddenNotUnauthorized() throws Exception {
        // Regression guard: the container ERROR dispatch must not mask the 403 as a 401.
        String token = registerCustomerAndGetToken("getadmin@test.com");
        mvc.perform(get("/api/admin/pricing/tiers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
