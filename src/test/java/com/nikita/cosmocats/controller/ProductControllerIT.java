package com.nikita.cosmocats.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikita.cosmocats.config.SecurityConfiguration;
import com.nikita.cosmocats.dto.ProductCreateRequest;
import com.nikita.cosmocats.dto.ProductResponse;
import com.nikita.cosmocats.exception.DuplicateProductNameException;
import com.nikita.cosmocats.exception.GlobalExceptionHandler;
import com.nikita.cosmocats.exception.ProductNotFoundException;
import com.nikita.cosmocats.security.JwtRoleConverter;
import com.nikita.cosmocats.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@Import({SecurityConfiguration.class, JwtRoleConverter.class, GlobalExceptionHandler.class})
class ProductControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void getProductsShouldReturnUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createProductShouldReturnCreatedWhenMockJwtIsProvided() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest("Star Catnip", new BigDecimal("25.50"));
        ProductResponse saved = new ProductResponse("1", "Star Catnip", new BigDecimal("25.50"));

        when(productService.createProduct(any(ProductCreateRequest.class))).thenReturn(saved);

        mockMvc.perform(post("/api/products")
                        .with(jwt().jwt(j -> j.claim("roles", List.of("ADMIN"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("1"))
                .andExpect(jsonPath("$.name").value("Star Catnip"))
                .andExpect(jsonPath("$.price").value(25.50));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductShouldReturnConflictWhenNameIsDuplicate() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest("Star Catnip", new BigDecimal("25.50"));
        when(productService.createProduct(any(ProductCreateRequest.class)))
                .thenThrow(new DuplicateProductNameException("Star Catnip"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate product"))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getProductsShouldReturnPagedResponse() throws Exception {
        ProductResponse product = new ProductResponse("1", "Comet Bed", new BigDecimal("120.00"));

        when(productService.getAllProducts(0, 10)).thenReturn(List.of(product));
        when(productService.count()).thenReturn(1L);

        mockMvc.perform(get("/api/products")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("1"))
                .andExpect(jsonPath("$.content[0].name").value("Comet Bed"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getProductByIdShouldReturnProductWhenFound() throws Exception {
        ProductResponse product = new ProductResponse("1", "Galaxy Milk", new BigDecimal("15.00"));
        when(productService.getProductById(1L)).thenReturn(product);

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("1"))
                .andExpect(jsonPath("$.name").value("Galaxy Milk"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getProductByIdShouldReturnNotFoundWhenMissing() throws Exception {
        when(productService.getProductById(999L))
                .thenThrow(new ProductNotFoundException(999L));

        mockMvc.perform(get("/api/products/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/api/products/999"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProductShouldReturnUpdatedProduct() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest("Galaxy Milk XL", new BigDecimal("29.99"));
        ProductResponse updated = new ProductResponse("1", "Galaxy Milk XL", new BigDecimal("29.99"));

        when(productService.updateProduct(eq(1L), any(ProductCreateRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Galaxy Milk XL"))
                .andExpect(jsonPath("$.price").value(29.99));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProductShouldReturnNoContent() throws Exception {
        doNothing().when(productService).deleteProduct(1L);

        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProductShouldReturnNotFoundWhenMissing() throws Exception {
        doThrow(new ProductNotFoundException(999L)).when(productService).deleteProduct(999L);

        mockMvc.perform(delete("/api/products/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductShouldReturnBadRequestWhenCosmicWordIsMissing() throws Exception {
        ProductCreateRequest invalidRequest = new ProductCreateRequest("Regular Milk", new BigDecimal("10.00"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/api/products"))
                .andExpect(jsonPath("$.detail", containsString("cosmic terms")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductShouldReportNotBlankWithoutCosmicWordErrorWhenNameIsNull() throws Exception {
        ProductCreateRequest invalidRequest = new ProductCreateRequest(null, new BigDecimal("10.00"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("must not be blank")))
                .andExpect(jsonPath("$.detail", not(containsString("cosmic terms"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductShouldReturnBadRequestWhenPriceIsNegative() throws Exception {
        ProductCreateRequest invalidRequest = new ProductCreateRequest("Galaxy Whiskers", new BigDecimal("-5.00"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}