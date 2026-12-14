package net.javaguides.ecommerce.repository;

import net.javaguides.ecommerce.entity.Customer;
import net.javaguides.ecommerce.entity.Order;
import net.javaguides.ecommerce.entity.OrderItem;
import net.javaguides.ecommerce.entity.Payment;
import net.javaguides.ecommerce.entity.PaymentMethod;
import net.javaguides.ecommerce.entity.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs against the real MySQL schema (seed data required); each test rolls back.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class OrderRepositoryTest {

    // Field injection is the standard for test classes; the no-@Autowired rule applies to production beans.
    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void should_generateOrderNumber_when_orderIsSaved() {
        // Arrange
        Order order = newOrder();

        // Act
        Order saved = orderRepository.saveAndFlush(order);

        // Assert
        assertThat(saved.getOrderNumber()).matches("ORD-[0-9A-F]{8}");
    }

    @Test
    void should_calculateSubtotal_when_orderItemIsSaved() {
        // Arrange
        Order order = newOrder();
        OrderItem item = OrderItem.builder()
                .product(productRepository.findBySku("ELEC-MOU-001").orElseThrow())
                .quantity(3)
                .unitPrice(new BigDecimal("24.99"))
                .build();
        order.addItem(item);

        // Act
        orderRepository.saveAndFlush(order);

        // Assert
        assertThat(item.getSubtotal()).isEqualByComparingTo("74.97");
    }

    @Test
    void should_cascadeItemsAndPayment_when_orderIsSaved() {
        // Arrange
        Order order = newOrder();
        order.addItem(OrderItem.builder()
                .product(productRepository.findBySku("BOOK-CLN-001").orElseThrow())
                .quantity(1)
                .unitPrice(new BigDecimal("32.50"))
                .build());
        order.setPayment(Payment.builder()
                .paymentMethod(PaymentMethod.UPI)
                .amount(new BigDecimal("32.50"))
                .build());

        // Act
        Order saved = orderRepository.saveAndFlush(order);

        // Assert
        assertThat(saved.getItems()).allSatisfy(i -> assertThat(i.getId()).isNotNull());
        assertThat(saved.getPayment().getId()).isNotNull();
    }

    private Order newOrder() {
        Customer customer = customerRepository.findByEmail("john.doe@example.com").orElseThrow();
        return Order.builder()
                .customer(customer)
                .shippingAddress("123 Maple Street, Springfield")
                .build();
    }
}
