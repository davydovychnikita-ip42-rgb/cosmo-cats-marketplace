package com.nikita.cosmocats.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainModelsTest {

    @Test
    void categoryShouldTrimNameAndRejectBlank() {
        Category category = new Category("  Cosmic Food  ");
        category.setId("cat-1");

        assertThat(category.getId()).isEqualTo("cat-1");
        assertThat(category.getName()).isEqualTo("Cosmic Food");

        assertThatThrownBy(() -> new Category("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank");
        assertThatThrownBy(() -> category.setName(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cartShouldCalculateTotalAndRejectInvalidProducts() {
        Cart cart = new Cart();
        cart.setId("cart-1");

        Product tuna = new Product("Star Tuna", new BigDecimal("10.50"));
        tuna.setId("p-1");
        Product milk = new Product("Galaxy Milk", new BigDecimal("5.25"));
        milk.setId("p-2");

        cart.addProduct(tuna);
        cart.addProduct(milk);

        assertThat(cart.getId()).isEqualTo("cart-1");
        assertThat(cart.getProducts()).hasSize(2);
        assertThat(cart.getTotalPrice()).isEqualByComparingTo("15.75");

        cart.removeProduct("p-1");
        assertThat(cart.getProducts()).hasSize(1);
        assertThat(cart.getTotalPrice()).isEqualByComparingTo("5.25");

        assertThatThrownBy(() -> cart.addProduct(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cart.addProduct(new Product("Null Star", null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cart.addProduct(new Product("Zero Star", BigDecimal.ZERO)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void orderShouldCalculateTotalSumAndEnforceInvariants() {
        Product p1 = new Product("Star Catnip", new BigDecimal("19.99"));
        Product p2 = new Product("Comet Toy", new BigDecimal("10.01"));

        Order order = new Order(List.of(p1, p2));
        order.setId("ord-1");

        assertThat(order.getId()).isEqualTo("ord-1");
        assertThat(order.getProducts()).hasSize(2);
        assertThat(order.getTotalSum()).isEqualByComparingTo("30.00");

        assertThatThrownBy(() -> new Order(Collections.emptyList()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one product");
        assertThatThrownBy(() -> new Order(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Order(Collections.singletonList(null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Order(List.of(new Product("Null Star", null))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Order(List.of(new Product("Free Star", new BigDecimal("-1.00")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive price");
    }
}