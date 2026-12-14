package net.javaguides.ecommerce.service;

import net.javaguides.ecommerce.dto.OrderItemRequest;
import net.javaguides.ecommerce.dto.OrderRequest;
import net.javaguides.ecommerce.dto.OrderResponse;
import net.javaguides.ecommerce.entity.Customer;
import net.javaguides.ecommerce.entity.Order;
import net.javaguides.ecommerce.entity.OrderItem;
import net.javaguides.ecommerce.entity.OrderStatus;
import net.javaguides.ecommerce.entity.Payment;
import net.javaguides.ecommerce.entity.PaymentMethod;
import net.javaguides.ecommerce.entity.PaymentStatus;
import net.javaguides.ecommerce.entity.Product;
import net.javaguides.ecommerce.exception.BusinessRuleException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.repository.CustomerRepository;
import net.javaguides.ecommerce.repository.OrderRepository;
import net.javaguides.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Long ORDER_ID = 1L;
    private static final Long CUSTOMER_ID = 5L;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    void should_reduceStockAndPriceOrder_when_orderIsPlaced() {
        // Arrange
        Product mouse = product(10L, "24.99", 150);
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        OrderResponse placed = orderService.placeOrder(orderRequest(10L, 3));

        // Assert
        assertThat(mouse.getStockQuantity()).isEqualTo(147);
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(placed.getTotalAmount()).isEqualByComparingTo("74.97");
        assertThat(placed.getPayment().getAmount()).isEqualByComparingTo("74.97");
        assertThat(placed.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void should_throwBusinessRuleException_when_stockIsInsufficient() {
        // Arrange
        Product mouse = product(10L, "24.99", 2);
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(orderRequest(10L, 3)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void should_throwResourceNotFoundException_when_customerDoesNotExist() {
        // Arrange
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(orderRequest(10L, 1)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Customer not found with id: 5");
        verifyNoInteractions(productRepository, orderRepository);
    }

    @Test
    void should_leaveStockUnchangedAndNotSave_when_stockIsInsufficient() {
        // Arrange
        Product mouse = product(10L, "24.99", 2);
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));

        // Act
        Throwable thrown = catchThrowable(() -> orderService.placeOrder(orderRequest(10L, 3)));

        // Assert
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
        assertThat(mouse.getStockQuantity()).isEqualTo(2);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void should_throwBusinessRuleException_when_cancellingDeliveredOrder() {
        // Arrange
        Order order = orderWith(OrderStatus.DELIVERED);
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));

        // Act & Assert
        assertThatThrownBy(() -> orderService.cancelOrder(ORDER_ID))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cannot change order ORD-TEST0001 from DELIVERED to CANCELLED");
        verifyNoInteractions(productRepository);
    }

    @Test
    void should_throwBusinessRuleException_when_cancellingAlreadyCancelledOrder() {
        // Arrange
        Product mouse = product(10L, "24.99", 150);
        Order order = orderWith(OrderStatus.CANCELLED, item(mouse, 3));
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));

        // Act
        Throwable thrown = catchThrowable(() -> orderService.cancelOrder(ORDER_ID));

        // Assert
        assertThat(thrown)
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cannot change order ORD-TEST0001 from CANCELLED to CANCELLED");
        assertThat(mouse.getStockQuantity()).isEqualTo(150);
    }

    @Test
    void should_throwBusinessRuleException_when_productIsInactive() {
        // Arrange
        Product mouse = product(10L, "24.99", 150);
        mouse.setActive(false);
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));

        // Act & Assert
        assertThatThrownBy(() -> orderService.placeOrder(orderRequest(10L, 1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void should_restoreStockForAllItems_when_orderIsCancelled() {
        // Arrange
        Product mouse = product(10L, "24.99", 147);
        Product book = product(20L, "32.50", 199);
        Order order = orderWith(OrderStatus.CONFIRMED, item(mouse, 3), item(book, 1));
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse, book));

        // Act
        OrderResponse cancelled = orderService.cancelOrder(ORDER_ID);

        // Assert
        assertThat(mouse.getStockQuantity()).isEqualTo(150);
        assertThat(book.getStockQuantity()).isEqualTo(200);
        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void should_refundPayment_when_cancelledOrderWasPaid() {
        // Arrange
        Product mouse = product(10L, "24.99", 0);
        Order order = orderWith(OrderStatus.PROCESSING, item(mouse, 1));
        order.setPayment(payment(PaymentStatus.COMPLETED));
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));

        // Act
        OrderResponse cancelled = orderService.cancelOrder(ORDER_ID);

        // Assert
        assertThat(cancelled.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void should_keepPaymentStatus_when_cancelledOrderWasNotPaid() {
        // Arrange
        Product mouse = product(10L, "24.99", 0);
        Order order = orderWith(OrderStatus.PENDING, item(mouse, 1));
        order.setPayment(payment(PaymentStatus.PENDING));
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));

        // Act
        OrderResponse cancelled = orderService.cancelOrder(ORDER_ID);

        // Assert
        assertThat(cancelled.getPayment().getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void should_throwBusinessRuleException_when_cancellingShippedOrder() {
        // Arrange
        Order order = orderWith(OrderStatus.SHIPPED);
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));

        // Act & Assert
        assertThatThrownBy(() -> orderService.cancelOrder(ORDER_ID))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("from SHIPPED to CANCELLED");
    }

    @Test
    void should_updateStatus_when_transitionIsAllowed() {
        // Arrange
        Order order = orderWith(OrderStatus.PENDING);
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));

        // Act
        OrderResponse updated = orderService.updateStatus(ORDER_ID, OrderStatus.CONFIRMED);

        // Assert
        assertThat(updated.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void should_throwBusinessRuleException_when_transitionSkipsAStep() {
        // Arrange
        Order order = orderWith(OrderStatus.PENDING);
        when(orderRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(order));

        // Act & Assert
        assertThatThrownBy(() -> orderService.updateStatus(ORDER_ID, OrderStatus.SHIPPED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("from PENDING to SHIPPED");
    }

    private static Customer customer() {
        return Customer.builder().id(CUSTOMER_ID).firstName("John").lastName("Doe").email("john@example.com").build();
    }

    private static OrderRequest orderRequest(Long productId, int quantity) {
        return OrderRequest.builder()
                .customerId(CUSTOMER_ID)
                .shippingAddress("123 Maple Street")
                .paymentMethod(PaymentMethod.CREDIT_CARD)
                .items(List.of(OrderItemRequest.builder().productId(productId).quantity(quantity).build()))
                .build();
    }

    private static Product product(Long id, String price, int stock) {
        return Product.builder()
                .id(id)
                .name("Product " + id)
                .sku("SKU-" + id)
                .price(new BigDecimal(price))
                .stockQuantity(stock)
                .active(true)
                .build();
    }

    private static OrderItem item(Product product, int quantity) {
        return OrderItem.builder().product(product).quantity(quantity).unitPrice(product.getPrice()).build();
    }

    private static Payment payment(PaymentStatus status) {
        return Payment.builder()
                .paymentMethod(PaymentMethod.CREDIT_CARD)
                .paymentStatus(status)
                .amount(new BigDecimal("24.99"))
                .build();
    }

    private static Order orderWith(OrderStatus status, OrderItem... items) {
        Order order = Order.builder()
                .id(ORDER_ID)
                .orderNumber("ORD-TEST0001")
                .customer(customer())
                .status(status)
                .build();
        for (OrderItem item : items) {
            order.addItem(item);
        }
        return order;
    }
}
