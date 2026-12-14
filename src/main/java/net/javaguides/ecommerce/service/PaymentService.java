package net.javaguides.ecommerce.service;

import lombok.RequiredArgsConstructor;
import net.javaguides.ecommerce.dto.PaymentResponse;
import net.javaguides.ecommerce.entity.Order;
import net.javaguides.ecommerce.entity.OrderStatus;
import net.javaguides.ecommerce.entity.Payment;
import net.javaguides.ecommerce.entity.PaymentStatus;
import net.javaguides.ecommerce.exception.BusinessRuleException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long orderId) {
        return PaymentResponse.fromEntity(findPayment(findOrder(orderId)));
    }

    /**
     * Records the payment outcome: PENDING → COMPLETED or FAILED only.
     * REFUNDED is set by cancelling the order, never directly.
     */
    public PaymentResponse updatePaymentStatus(Long orderId, PaymentStatus newStatus) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        Payment payment = findPayment(order);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessRuleException("Order " + order.getOrderNumber() + " is cancelled");
        }
        if (payment.getPaymentStatus() != PaymentStatus.PENDING
                || (newStatus != PaymentStatus.COMPLETED && newStatus != PaymentStatus.FAILED)) {
            throw new BusinessRuleException("Cannot change payment from " + payment.getPaymentStatus()
                    + " to " + newStatus);
        }

        payment.setPaymentStatus(newStatus);
        return PaymentResponse.fromEntity(payment);
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
    }

    private Payment findPayment(Order order) {
        if (order.getPayment() == null) {
            throw new ResourceNotFoundException("Payment for order", order.getId());
        }
        return order.getPayment();
    }
}
