package com.nikita.cosmocats.service;

import com.nikita.cosmocats.domain.Product;
import com.nikita.cosmocats.dto.ProductCreateRequest;
import com.nikita.cosmocats.dto.ProductResponse;
import com.nikita.cosmocats.exception.ProductNotFoundException;
import com.nikita.cosmocats.mapper.ProductMapper;
import com.nikita.cosmocats.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Spy
    private ProductMapper productMapper = new ProductMapper();

    @InjectMocks
    private ProductService productService;

    @Test
    void createProductShouldSaveAndReturnDto() {
        Product savedEntity = new Product("Star Catnip", new BigDecimal("19.99"));
        savedEntity.setId(1L);
        when(productRepository.save(any(Product.class))).thenReturn(savedEntity);

        ProductResponse saved = productService.createProduct(
                new ProductCreateRequest("Star Catnip", new BigDecimal("19.99")));

        assertThat(saved.id()).isEqualTo("1");
        assertThat(saved.name()).isEqualTo("Star Catnip");
        assertThat(saved.price()).isEqualByComparingTo("19.99");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void getAllProductsShouldReturnPagedSortedDtos() {
        Product product = new Product("Galaxy Toy", new BigDecimal("9.99"));
        product.setId(1L);
        PageRequest expected = PageRequest.of(0, 10, Sort.by("id"));
        when(productRepository.findAll(expected)).thenReturn(new PageImpl<>(List.of(product)));

        List<ProductResponse> result = productService.getAllProducts(0, 10);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("1");
        assertThat(result.get(0).name()).isEqualTo("Galaxy Toy");
    }

    @Test
    void getProductByIdShouldReturnDtoWhenFound() {
        Product product = new Product("Comet Laser", new BigDecimal("15.00"));
        product.setId(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductResponse found = productService.getProductById(1L);

        assertThat(found.id()).isEqualTo("1");
        assertThat(found.price()).isEqualByComparingTo("15.00");
    }

    @Test
    void getProductByIdShouldThrowWhenUnknownId() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void updateProductShouldModifySaveAndReturnDto() {
        Product existing = new Product("Star Collar", new BigDecimal("30.00"));
        existing.setId(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(productRepository.save(existing)).thenReturn(existing);

        ProductResponse result = productService.updateProduct(
                1L, new ProductCreateRequest("Star Collar Deluxe", new BigDecimal("45.50")));

        assertThat(result.id()).isEqualTo("1");
        assertThat(result.name()).isEqualTo("Star Collar Deluxe");
        assertThat(result.price()).isEqualByComparingTo("45.50");
        verify(productRepository).save(existing);
    }

    @Test
    void updateProductShouldThrowWhenUnknownId() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(
                99L, new ProductCreateRequest("Comet Bowl", new BigDecimal("10.00"))))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void deleteProductShouldDeleteWhenExists() {
        when(productRepository.existsById(1L)).thenReturn(true);

        productService.deleteProduct(1L);

        verify(productRepository).deleteById(1L);
    }

    @Test
    void deleteProductShouldThrowWhenUnknownId() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.deleteProduct(99L))
                .isInstanceOf(ProductNotFoundException.class);
        verify(productRepository, never()).deleteById(anyLong());
    }

    @Test
    void countShouldReturnRepositoryCount() {
        when(productRepository.count()).thenReturn(5L);

        assertThat(productService.count()).isEqualTo(5L);
    }
}