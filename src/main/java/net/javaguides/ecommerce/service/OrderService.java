package net.javaguides.ecommerce.service;

import lombok.RequiredArgsConstructor;
import net.javaguides.ecommerce.dto.OrderItemRequest;
import net.javaguides.ecommerce.dto.OrderRequest;
import net.javaguides.ecommerce.dto.OrderResponse;
import net.javaguides.ecommerce.entity.Customer;
import net.javaguides.ecommerce.entity.Order;
import net.javaguides.ecommerce.entity.OrderItem;
import net.javaguides.ecommerce.entity.OrderStatus;
import net.javaguides.ecommerce.entity.Payment;
import net.javaguides.ecommerce.entity.PaymentStatus;
import net.javaguides.ecommerce.entity.Product;
import net.javaguides.ecommerce.exception.BusinessRuleException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.repository.CustomerRepository;
import net.javaguides.ecommerce.repository.OrderRepository;
import net.javaguides.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;

    /**
     * Places an order and reduces stock immediately (not at shipment).
     * Unit prices come from the products; a PENDING payment for the total is created with the order.
     */
    public OrderResponse placeOrder(OrderRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", request.getCustomerId()));
        Map<Long, Product> products = lockProducts(
                request.getItems().stream().map(OrderItemRequest::getProductId).toList());

        Order order = Order.builder()
                .customer(customer)
                .shippingAddress(request.getShippingAddress())
                .notes(request.getNotes())
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest itemRequest : request.getItems()) {
            Product product = products.get(itemRequest.getProductId());
            if (product == null) {
                throw new ResourceNotFoundException("Product", itemRequest.getProductId());
            }
            validateStock(product, itemRequest.getQuantity());

            product.setStockQuantity(product.getStockQuantity() - itemRequest.getQuantity());
            order.addItem(OrderItem.builder()
                    .product(product)
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(product.getPrice())
                    .build());
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
        }

        total = total.setScale(2, RoundingMode.HALF_UP);
        order.setTotalAmount(total);
        order.setPayment(Payment.builder()
                .paymentMethod(request.getPaymentMethod())
                .amount(total)
                .build());

        return OrderResponse.fromEntity(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        return orderRepository.findWithDetailsById(id)
                .map(OrderResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .map(OrderResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderNumber));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(Long customerId, OrderStatus status) {
        List<Order> orders;
        if (customerId != null && status != null) {
            orders = orderRepository.findByCustomerIdAndStatusOrderByCreatedAtDesc(customerId, status);
        } else if (customerId != null) {
            orders = orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        } else if (status != null) {
            orders = orderRepository.findByStatusOrderByCreatedAtDesc(status);
        } else {
            orders = orderRepository.findAllByOrderByCreatedAtDesc();
        }
        return orders.stream().map(OrderResponse::fromEntity).toList();
    }

    /** Moves an order to a new status, enforcing the one-way lifecycle. */
    public OrderResponse updateStatus(Long orderId, OrderStatus newStatus) {
        if (newStatus == OrderStatus.CANCELLED) {
            return cancelOrder(orderId);
        }
        Order order = lockOrder(orderId);
        validateTransition(order, newStatus);
        order.setStatus(newStatus);
        return OrderResponse.fromEntity(order);
    }

    /** Cancels an order, restores stock for every item and refunds a completed payment. */
    public OrderResponse cancelOrder(Long orderId) {
        Order order = lockOrder(orderId);
        validateTransition(order, OrderStatus.CANCELLED);

        Map<Long, Product> products = lockProducts(
                order.getItems().stream().map(item -> item.getProduct().getId()).toList());
        for (OrderItem item : order.getItems()) {
            Product product = products.get(item.getProduct().getId());
            product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
        }

        Payment payment = order.getPayment();
        if (payment != null && payment.getPaymentStatus() == PaymentStatus.COMPLETED) {
            payment.setPaymentStatus(PaymentStatus.REFUNDED);
        }

        order.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.fromEntity(order);
    }

    private Order lockOrder(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
    }

    private Map<Long, Product> lockProducts(Collection<Long> productIds) {
        return productRepository.findAllByIdForUpdate(productIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }

    private void validateStock(Product product, int quantity) {
        if (!product.getActive()) {
            throw new BusinessRuleException("Product " + product.getSku() + " is not available");
        }
        // Checked against the running stock, so two lines for the same product are both counted.
        if (product.getStockQuantity() < quantity) {
            throw new BusinessRuleException("Insufficient stock for product " + product.getSku()
                    + ": requested " + quantity + ", available " + product.getStockQuantity());
        }
    }

    private void validateTransition(Order order, OrderStatus newStatus) {
        if (!order.getStatus().canTransitionTo(newStatus)) {
            throw new BusinessRuleException("Cannot change order " + order.getOrderNumber()
                    + " from " + order.getStatus() + " to " + newStatus);
        }
    }
}
