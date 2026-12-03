package com.nikita.cosmocats.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikita.cosmocats.domain.Product;
import com.nikita.cosmocats.dto.ProductCreateRequest;
import com.nikita.cosmocats.exception.DuplicateProductNameException;
import com.nikita.cosmocats.exception.GlobalExceptionHandler;
import com.nikita.cosmocats.exception.ProductNotFoundException;
import com.nikita.cosmocats.mapper.ProductMapper;
import com.nikita.cosmocats.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@Import({ProductMapper.class, GlobalExceptionHandler.class})
class ProductControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @Test
    void createProductShouldReturnCreatedWhenRequestIsValid() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest("Star Catnip", new BigDecimal("25.50"));
        Product saved = new Product("Star Catnip", new BigDecimal("25.50"));
        saved.setId("prod-1");

        when(productService.createProduct(any(Product.class))).thenReturn(saved);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("prod-1"))
                .andExpect(jsonPath("$.name").value("Star Catnip"))
                .andExpect(jsonPath("$.price").value(25.50));
    }

    @Test
    void createProductShouldReturnConflictWhenNameIsDuplicate() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest("Star Catnip", new BigDecimal("25.50"));
        when(productService.createProduct(any(Product.class)))
                .thenThrow(new DuplicateProductNameException("Star Catnip"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate product"))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getProductsShouldReturnPagedResponse() throws Exception {
        Product product = new Product("Comet Bed", new BigDecimal("120.00"));
        product.setId("prod-1");

        when(productService.getAllProducts(0, 10)).thenReturn(List.of(product));
        when(productService.count()).thenReturn(1L);

        mockMvc.perform(get("/api/products")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("prod-1"))
                .andExpect(jsonPath("$.content[0].name").value("Comet Bed"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getProductByIdShouldReturnProductWhenFound() throws Exception {
        Product product = new Product("Galaxy Milk", new BigDecimal("15.00"));
        product.setId("prod-1");
        when(productService.getProductById("prod-1")).thenReturn(product);

        mockMvc.perform(get("/api/products/prod-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("prod-1"))
                .andExpect(jsonPath("$.name").value("Galaxy Milk"));
    }

    @Test
    void getProductByIdShouldReturnNotFoundWhenMissing() throws Exception {
        when(productService.getProductById("missing"))
                .thenThrow(new ProductNotFoundException("missing"));

        mockMvc.perform(get("/api/products/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/api/products/missing"));
    }

    @Test
    void updateProductShouldReturnUpdatedProduct() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest("Galaxy Milk XL", new BigDecimal("29.99"));
        Product updated = new Product("Galaxy Milk XL", new BigDecimal("29.99"));
        updated.setId("prod-1");

        when(productService.updateProduct(eq("prod-1"), any(Product.class))).thenReturn(updated);

        mockMvc.perform(put("/api/products/prod-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Galaxy Milk XL"))
                .andExpect(jsonPath("$.price").value(29.99));
    }

    @Test
    void deleteProductShouldReturnNoContent() throws Exception {
        doNothing().when(productService).deleteProduct("prod-1");

        mockMvc.perform(delete("/api/products/prod-1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteProductShouldReturnNotFoundWhenMissing() throws Exception {
        doThrow(new ProductNotFoundException("missing")).when(productService).deleteProduct("missing");

        mockMvc.perform(delete("/api/products/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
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
    void createProductShouldReturnBadRequestWhenPriceIsNegative() throws Exception {
        ProductCreateRequest invalidRequest = new ProductCreateRequest("Galaxy Whiskers", new BigDecimal("-5.00"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}