package com.nikita.cosmocats.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikita.cosmocats.config.SecurityConfiguration;
import com.nikita.cosmocats.dto.CategoryCreateRequest;
import com.nikita.cosmocats.dto.CategoryResponse;
import com.nikita.cosmocats.exception.CategoryNotFoundException;
import com.nikita.cosmocats.exception.GlobalExceptionHandler;
import com.nikita.cosmocats.security.ApiKeyAuthenticationFilter;
import com.nikita.cosmocats.security.JwtRoleConverter;
import com.nikita.cosmocats.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CategoryController.class)
@Import({SecurityConfiguration.class, JwtRoleConverter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "security.api-key=test-api-key")
class CategoryControllerIT {

    private static final String VALID_API_KEY = "test-api-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CategoryService categoryService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void getCategoriesShouldReturnUnauthorizedWhenApiKeyMissing() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void getCategoriesShouldReturnUnauthorizedWhenApiKeyInvalid() throws Exception {
        mockMvc.perform(get("/api/categories")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, "invalid-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void createAndGetCategoriesShouldSucceedWithValidApiKey() throws Exception {
        CategoryResponse response = new CategoryResponse(1L, "Space Treats");
        when(categoryService.createCategory(any(CategoryCreateRequest.class))).thenReturn(response);
        when(categoryService.getAllCategories()).thenReturn(List.of(response));
        when(categoryService.getCategoryById(1L)).thenReturn(response);

        mockMvc.perform(post("/api/categories")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryCreateRequest("Space Treats"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Space Treats"));

        mockMvc.perform(get("/api/categories")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, VALID_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Space Treats"));

        mockMvc.perform(get("/api/categories/1")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, VALID_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getCategoryByIdShouldReturnNotFoundWhenMissing() throws Exception {
        when(categoryService.getCategoryById(404L)).thenThrow(new CategoryNotFoundException(404L));

        mockMvc.perform(get("/api/categories/404")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, VALID_API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }

    @Test
    void deleteCategoryShouldReturnNoContent() throws Exception {
        doNothing().when(categoryService).deleteById(1L);

        mockMvc.perform(delete("/api/categories/1")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, VALID_API_KEY))
                .andExpect(status().isNoContent());
    }
}