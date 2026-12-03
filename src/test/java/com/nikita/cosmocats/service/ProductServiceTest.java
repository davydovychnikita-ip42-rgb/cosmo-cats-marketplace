package com.nikita.cosmocats.service;

import com.nikita.cosmocats.domain.Product;
import com.nikita.cosmocats.exception.DuplicateProductNameException;
import com.nikita.cosmocats.exception.ProductNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductServiceTest {

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService();
    }

    @Test
    void createProductShouldSaveAndReturnProduct() {
        Product product = new Product("Star Catnip", new BigDecimal("19.99"));

        Product saved = productService.createProduct(product);

        assertThat(saved.getId()).isNotBlank();
        assertThat(saved.getName()).isEqualTo("Star Catnip");
        assertThat(saved.getPrice()).isEqualByComparingTo("19.99");
        assertThat(productService.count()).isEqualTo(1L);
    }

    @Test
    void createProductShouldThrowWhenDuplicateNameExists() {
        productService.createProduct(new Product("Galaxy Milk", new BigDecimal("15.00")));

        assertThatThrownBy(() -> productService.createProduct(new Product("galaxy milk", new BigDecimal("20.00"))))
                .isInstanceOf(DuplicateProductNameException.class)
                .hasMessageContaining("galaxy milk");
    }

    @Test
    void getProductByIdShouldReturnProductWhenFound() {
        Product saved = productService.createProduct(new Product("Comet Yarn", new BigDecimal("12.50")));

        Product found = productService.getProductById(saved.getId());

        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getName()).isEqualTo("Comet Yarn");
        assertThat(found.getPrice()).isEqualByComparingTo("12.50");
    }

    @Test
    void getProductByIdShouldThrowWhenUnknownId() {
        assertThatThrownBy(() -> productService.getProductById("missing-id"))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("missing-id");
    }

    @Test
    void updateProductShouldModifyExistingProduct() {
        Product saved = productService.createProduct(new Product("Star Collar", new BigDecimal("30.00")));
        Product update = new Product("Star Collar Deluxe", new BigDecimal("45.50"));

        Product result = productService.updateProduct(saved.getId(), update);

        assertThat(result.getId()).isEqualTo(saved.getId());
        assertThat(result.getName()).isEqualTo("Star Collar Deluxe");
        assertThat(result.getPrice()).isEqualByComparingTo("45.50");
    }

    @Test
    void updateProductShouldAllowKeepingSameNameForSameProduct() {
        Product saved = productService.createProduct(new Product("Space Bed", new BigDecimal("50.00")));

        Product result = productService.updateProduct(saved.getId(), new Product("Space Bed", new BigDecimal("55.00")));

        assertThat(result.getPrice()).isEqualByComparingTo("55.00");
    }

    @Test
    void updateProductShouldThrowWhenUnknownId() {
        Product update = new Product("Comet Bowl", new BigDecimal("10.00"));

        assertThatThrownBy(() -> productService.updateProduct("unknown-id", update))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("unknown-id");
    }

    @Test
    void updateProductShouldThrowWhenRenamingToExistingProductName() {
        Product first = productService.createProduct(new Product("Star Tuna", new BigDecimal("10.00")));
        productService.createProduct(new Product("Galaxy Treats", new BigDecimal("12.00")));

        assertThatThrownBy(() -> productService.updateProduct(first.getId(), new Product("galaxy treats", new BigDecimal("15.00"))))
                .isInstanceOf(DuplicateProductNameException.class);
    }

    @Test
    void deleteProductShouldRemoveProduct() {
        Product saved = productService.createProduct(new Product("Space Laser", new BigDecimal("9.99")));

        productService.deleteProduct(saved.getId());

        assertThat(productService.count()).isZero();
        assertThatThrownBy(() -> productService.getProductById(saved.getId()))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void deleteProductShouldThrowWhenUnknownId() {
        assertThatThrownBy(() -> productService.deleteProduct("unknown-id"))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void getAllProductsShouldReturnPagedNonOverlappingResults() {
        for (int i = 1; i <= 5; i++) {
            Product product = new Product("Galaxy Toy " + i, BigDecimal.valueOf(10L * i));
            product.setId("id-" + i);
            productService.createProduct(product);
        }

        List<Product> firstPage = productService.getAllProducts(0, 2);
        List<Product> secondPage = productService.getAllProducts(1, 2);
        List<Product> lastPage = productService.getAllProducts(2, 2);
        List<Product> emptyPage = productService.getAllProducts(5, 2);

        assertThat(firstPage).extracting(Product::getId).containsExactly("id-1", "id-2");
        assertThat(secondPage).extracting(Product::getId).containsExactly("id-3", "id-4");
        assertThat(lastPage).extracting(Product::getId).containsExactly("id-5");
        assertThat(emptyPage).isEmpty();
    }

    @Test
    void countShouldReturnZeroWhenDatabaseIsEmpty() {
        assertThat(productService.count()).isZero();
    }
}