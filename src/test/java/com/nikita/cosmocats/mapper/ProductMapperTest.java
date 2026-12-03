package com.nikita.cosmocats.mapper;

import com.nikita.cosmocats.domain.Product;
import com.nikita.cosmocats.dto.ProductCreateRequest;
import com.nikita.cosmocats.dto.ProductResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProductMapperTest {

    private final ProductMapper mapper = new ProductMapper();

    @Test
    void toProductShouldMapRequestPreservingName() {
        ProductCreateRequest request = new ProductCreateRequest("Space Helmet", new BigDecimal("99.50"));

        Product domain = mapper.toProduct(request);

        assertThat(domain.getId()).isNull();
        assertThat(domain.getName()).isEqualTo("Space Helmet");
        assertThat(domain.getPrice()).isEqualByComparingTo("99.50");
    }

    @Test
    void toProductDtoShouldMapAllFields() {
        Product product = new Product("Comet Laser", new BigDecimal("45.00"));
        product.setId(1L);

        ProductResponse response = mapper.toProductDto(product);

        assertThat(response.id()).isEqualTo("1");
        assertThat(response.name()).isEqualTo("Comet Laser");
        assertThat(response.price()).isEqualByComparingTo("45.00");
    }

    @Test
    void toProductDtoShouldHandleNullId() {
        Product product = new Product("Star Milk", new BigDecimal("12.00"));

        ProductResponse response = mapper.toProductDto(product);

        assertThat(response.id()).isNull();
    }
}