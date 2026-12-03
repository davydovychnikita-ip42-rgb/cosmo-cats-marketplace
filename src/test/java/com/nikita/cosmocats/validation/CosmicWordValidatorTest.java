package com.nikita.cosmocats.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CosmicWordValidatorTest {

    private final CosmicWordValidator validator = new CosmicWordValidator();

    @ParameterizedTest
    @ValueSource(strings = {"Star Catnip", "Galaxy Toy", "Comet Laser", "space helmet"})
    void isValidShouldReturnTrueForCosmicWords(String value) {
        assertThat(validator.isValid(value, null)).isTrue();
    }

    @Test
    void isValidShouldReturnFalseWhenCosmicWordMissing() {
        assertThat(validator.isValid("Regular Milk", null)).isFalse();
    }

    @Test
    void isValidShouldReturnTrueWhenValueIsNullOrBlank() {
        assertThat(validator.isValid(null, null)).isTrue();
        assertThat(validator.isValid("   ", null)).isTrue();
    }
}