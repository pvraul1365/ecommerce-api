package net.javaguides.ecommerce.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.javaguides.ecommerce.dto.OrderRequest;
import net.javaguides.ecommerce.dto.OrderResponse;
import net.javaguides.ecommerce.dto.OrderStatusUpdateRequest;
import net.javaguides.ecommerce.dto.PaymentResponse;
import net.javaguides.ecommerce.dto.PaymentStatusUpdateRequest;
import net.javaguides.ecommerce.entity.OrderStatus;
import net.javaguides.ecommerce.service.OrderService;
import net.javaguides.ecommerce.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody OrderRequest request) {
        return orderService.placeOrder(request);
    }

    @GetMapping
    public List<OrderResponse> getOrders(@RequestParam(required = false) Long customerId,
                                         @RequestParam(required = false) OrderStatus status) {
        return orderService.getOrders(customerId, status);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable Long id) {
        return orderService.getOrder(id);
    }

    @GetMapping("/number/{orderNumber}")
    public OrderResponse getOrderByNumber(@PathVariable String orderNumber) {
        return orderService.getOrderByNumber(orderNumber);
    }

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusUpdateRequest request) {
        return orderService.updateStatus(id, request.getStatus());
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }

    @GetMapping("/{id}/payment")
    public PaymentResponse getPayment(@PathVariable Long id) {
        return paymentService.getPayment(id);
    }

    @PatchMapping("/{id}/payment")
    public PaymentResponse updatePaymentStatus(@PathVariable Long id,
                                               @Valid @RequestBody PaymentStatusUpdateRequest request) {
        return paymentService.updatePaymentStatus(id, request.getStatus());
    }
}
