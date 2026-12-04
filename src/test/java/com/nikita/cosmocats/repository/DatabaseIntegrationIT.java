package com.nikita.cosmocats.repository;

import com.nikita.cosmocats.TestcontainersConfiguration;
import com.nikita.cosmocats.domain.Category;
import com.nikita.cosmocats.domain.Order;
import com.nikita.cosmocats.domain.OrderItem;
import com.nikita.cosmocats.domain.Product;
import com.nikita.cosmocats.dto.CategoryCreateRequest;
import com.nikita.cosmocats.dto.CategoryResponse;
import com.nikita.cosmocats.dto.ProductCreateRequest;
import com.nikita.cosmocats.dto.ProductResponse;
import com.nikita.cosmocats.exception.CategoryNotFoundException;
import com.nikita.cosmocats.mapper.CategoryMapper;
import com.nikita.cosmocats.mapper.ProductMapper;
import com.nikita.cosmocats.service.CategoryService;
import com.nikita.cosmocats.service.OrderService;
import com.nikita.cosmocats.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TestcontainersConfiguration.class,
        CategoryMapper.class,
        ProductMapper.class,
        CategoryService.class,
        ProductService.class,
        OrderService.class
})
class DatabaseIntegrationIT {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void shouldPerformCategoryCrud() {
        CategoryResponse saved = categoryService.createCategory(new CategoryCreateRequest("Space Treats"));
        assertThat(saved.id()).isNotNull();
        assertThat(categoryService.getCategoryById(saved.id()).name()).isEqualTo("Space Treats");
        assertThat(categoryService.getAllCategories()).extracting(CategoryResponse::name).contains("Space Treats");
        assertThat(categoryRepository.findByName("Space Treats")).isPresent();

        categoryService.deleteById(saved.id());
        assertThatThrownBy(() -> categoryService.getCategoryById(saved.id()))
                .isInstanceOf(CategoryNotFoundException.class);
        assertThatThrownBy(() -> categoryService.deleteById(saved.id()))
                .isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void shouldPerformProductCrudViaDtos() {
        ProductResponse created = productService.createProduct(
                new ProductCreateRequest("Star Helmet", new BigDecimal("50.00")));
        Long id = Long.valueOf(created.id());

        assertThat(productService.getProductById(id).name()).isEqualTo("Star Helmet");

        ProductResponse updated = productService.updateProduct(
                id, new ProductCreateRequest("Star Helmet Pro", new BigDecimal("75.00")));
        assertThat(updated.name()).isEqualTo("Star Helmet Pro");
        assertThat(updated.price()).isEqualByComparingTo("75.00");

        productService.deleteProduct(id);
        assertThat(productRepository.findById(id)).isEmpty();
    }

    @Test
    void shouldEnforceUniqueProductNameWithinCategory() {
        Category category = categoryRepository.saveAndFlush(new Category("Cosmic Gear"));
        productRepository.saveAndFlush(new Product("Star Helmet", new BigDecimal("50.00"), category));
        assertThat(productRepository.findByCategoryId(category.getId())).hasSize(1);

        Product duplicate = new Product("Star Helmet", new BigDecimal("60.00"), category);
        assertThatThrownBy(() -> productRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldEnforceUniqueCategoryName() {
        categoryRepository.saveAndFlush(new Category("Unique Treats"));

        assertThatThrownBy(() -> categoryRepository.saveAndFlush(new Category("Unique Treats")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackTransactionLeavingNothingBehind() {
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            categoryRepository.saveAndFlush(new Category("Rollback Nebula"));
            throw new IllegalStateException("Simulated failure");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(categoryRepository.findByName("Rollback Nebula")).isEmpty();
    }

    @Test
    void shouldReturnNonOverlappingSortedPagesEvenAfterUpdate() {
        Category category = categoryRepository.saveAndFlush(new Category("Paged Gear"));
        List<Product> saved = productRepository.saveAllAndFlush(List.of(
                new Product("Star Item 1", new BigDecimal("10.00"), category),
                new Product("Star Item 2", new BigDecimal("20.00"), category),
                new Product("Star Item 3", new BigDecimal("30.00"), category),
                new Product("Star Item 4", new BigDecimal("40.00"), category),
                new Product("Star Item 5", new BigDecimal("50.00"), category)
        ));

        saved.get(0).setPrice(new BigDecimal("99.00"));
        productRepository.saveAndFlush(saved.get(0));

        List<ProductResponse> page0 = productService.getAllProducts(0, 2);
        List<ProductResponse> page1 = productService.getAllProducts(1, 2);
        List<ProductResponse> page2 = productService.getAllProducts(2, 2);

        List<Long> page0Ids = page0.stream().map(p -> Long.valueOf(p.id())).toList();
        List<Long> page1Ids = page1.stream().map(p -> Long.valueOf(p.id())).toList();
        List<Long> page2Ids = page2.stream().map(p -> Long.valueOf(p.id())).toList();

        assertThat(page0Ids).hasSize(2).isSorted();
        assertThat(page1Ids).hasSize(2).isSorted().doesNotContainAnyElementsOf(page0Ids);
        assertThat(page2Ids).hasSize(1).doesNotContainAnyElementsOf(page0Ids).doesNotContainAnyElementsOf(page1Ids);
        assertThat(page0Ids.get(1)).isLessThan(page1Ids.get(0));
        assertThat(page1Ids.get(1)).isLessThan(page2Ids.get(0));
    }

    @Test
    void shouldCreateExpectedDatabaseIndexes() {
        List<String> indexes = jdbcTemplate.queryForList(
                "SELECT indexname FROM pg_indexes WHERE schemaname = 'public'",
                String.class
        );

        assertThat(indexes).contains(
                "idx_products_name",
                "idx_orders_customer_email",
                "uq_products_name_category",
                "uq_categories_name",
                "uq_orders_order_number"
        );
    }

    @Test
    void shouldSaveOrderWithNaturalIdAndReturnMostBoughtProductsProjection() {
        Category category = categoryRepository.saveAndFlush(new Category("Galactic Toys"));
        Product laser = productRepository.saveAndFlush(new Product("Comet Laser", new BigDecimal("12.50"), category));
        Product catnip = productRepository.saveAndFlush(new Product("Star Catnip", new BigDecimal("8.00"), category));

        Order order1 = new Order("ORD-COSMO-001", "cat1@galaxy.space");
        order1.addItem(new OrderItem(laser, 2, laser.getPrice()));
        order1.addItem(new OrderItem(catnip, 5, catnip.getPrice()));
        Order savedOrder1 = orderService.createOrder(order1);

        Order order2 = new Order("ORD-COSMO-002", "cat2@galaxy.space");
        order2.addItem(new OrderItem(laser, 1, laser.getPrice()));
        orderService.createOrder(order2);

        Order foundByNaturalId = orderService.findByOrderNumber("ORD-COSMO-001").orElseThrow();
        assertThat(foundByNaturalId.getId()).isEqualTo(savedOrder1.getId());
        assertThat(foundByNaturalId.getCustomerEmail()).isEqualTo("cat1@galaxy.space");
        assertThat(foundByNaturalId.getCreatedAt()).isNotNull();
        assertThat(foundByNaturalId.getItems()).hasSize(2);
        assertThat(foundByNaturalId.getTotalSum()).isEqualByComparingTo("65.00");

        List<ProductSalesProjection> report = orderService.getMostFrequentlyBoughtProducts();
        assertThat(report).hasSize(2);
        assertThat(report.get(0).getProductName()).isEqualTo("Star Catnip");
        assertThat(report.get(0).getTotalQuantitySold()).isEqualTo(5L);
        assertThat(report.get(1).getProductName()).isEqualTo("Comet Laser");
        assertThat(report.get(1).getTotalQuantitySold()).isEqualTo(3L);

        orderService.deleteById(savedOrder1.getId());
        assertThat(orderService.findByOrderNumber("ORD-COSMO-001")).isEmpty();
    }
}