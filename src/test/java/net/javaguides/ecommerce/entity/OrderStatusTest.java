package net.javaguides.ecommerce.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed={2}")
    @CsvSource({
            "PENDING,    CONFIRMED,  true",
            "PENDING,    CANCELLED,  true",
            "PENDING,    PROCESSING, false",
            "CONFIRMED,  PROCESSING, true",
            "CONFIRMED,  CANCELLED,  true",
            "CONFIRMED,  PENDING,    false",
            "PROCESSING, SHIPPED,    true",
            "PROCESSING, CANCELLED,  true",
            "PROCESSING, DELIVERED,  false",
            "SHIPPED,    DELIVERED,  true",
            "SHIPPED,    CANCELLED,  false",
            "DELIVERED,  REFUNDED,   false",
            "DELIVERED,  CANCELLED,  false",
            "CANCELLED,  PENDING,    false",
            "REFUNDED,   PENDING,    false"
    })
    void should_matchLifecycleTable_when_checkingTransition(OrderStatus from, OrderStatus to, boolean allowed) {
        // Arrange (from CSV row)

        // Act
        boolean result = from.canTransitionTo(to);

        // Assert
        assertThat(result).isEqualTo(allowed);
    }
}
