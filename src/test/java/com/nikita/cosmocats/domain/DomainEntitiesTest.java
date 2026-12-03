package com.nikita.cosmocats.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainEntitiesTest {

    @Test
    void categoryShouldValidateAndTrimName() {
        Category category = new Category("  Cosmic Food  ");
        category.setId(1L);
        assertThat(category.getId()).isEqualTo(1L);
        assertThat(category.getName()).isEqualTo("Cosmic Food");

        assertThatThrownBy(() -> new Category("   "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> category.setName(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cartShouldCalculateTotalAndRejectInvalidProducts() {
        Cart cart = new Cart();
        cart.setId("cart-1");

        Product tuna = new Product("Star Tuna", new BigDecimal("10.50"));
        tuna.setId(1L);
        Product milk = new Product("Galaxy Milk", new BigDecimal("5.25"));
        milk.setId(2L);

        cart.addProduct(tuna);
        cart.addProduct(milk);

        assertThat(cart.getId()).isEqualTo("cart-1");
        assertThat(cart.getProducts()).hasSize(2);
        assertThat(cart.getTotalPrice()).isEqualByComparingTo("15.75");

        cart.removeProduct(1L);
        assertThat(cart.getProducts()).hasSize(1);
        assertThat(cart.getTotalPrice()).isEqualByComparingTo("5.25");

        assertThatThrownBy(() -> cart.addProduct(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cart.addProduct(new Product("Null Star", null))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cart.addProduct(new Product("Zero Star", BigDecimal.ZERO))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void orderAndOrderItemShouldTrackFieldsAndTotalSum() {
        Category category = new Category("Toys");
        Product product = new Product("Star Tuna", new BigDecimal("10.00"), category);
        product.setId(2L);
        assertThat(product.getCategory()).isEqualTo(category);

        Order order = new Order("ORD-100", "test@galaxy.space");
        LocalDateTime now = LocalDateTime.now();
        order.setId(3L);
        order.setOrderNumber("ORD-101");
        order.setCustomerEmail("cat@galaxy.space");
        order.setCreatedAt(now);

        OrderItem item = new OrderItem();
        item.setProduct(product);
        item.setQuantity(4);
        item.setPriceAtPurchase(new BigDecimal("10.00"));
        order.addItem(item);

        assertThat(order.getId()).isEqualTo(3L);
        assertThat(order.getOrderNumber()).isEqualTo("ORD-101");
        assertThat(order.getCustomerEmail()).isEqualTo("cat@galaxy.space");
        assertThat(order.getCreatedAt()).isEqualTo(now);
        assertThat(order.getTotalSum()).isEqualByComparingTo("40.00");
        assertThat(item.getId()).isNull();
        assertThat(item.getOrder()).isEqualTo(order);
        assertThat(item.getProduct()).isEqualTo(product);
        assertThat(item.getQuantity()).isEqualTo(4);
        assertThat(item.getPriceAtPurchase()).isEqualByComparingTo("10.00");

        assertThatThrownBy(() -> new Order(" ", "cat@galaxy.space")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Order("ORD-1", " ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> order.addItem(null)).isInstanceOf(IllegalArgumentException.class);
    }
}