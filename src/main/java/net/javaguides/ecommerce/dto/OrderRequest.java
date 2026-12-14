package net.javaguides.ecommerce.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.javaguides.ecommerce.entity.PaymentMethod;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderRequest {

    @NotNull
    private Long customerId;

    @NotBlank
    private String shippingAddress;

    private String notes;

    @NotNull
    private PaymentMethod paymentMethod;

    @NotEmpty
    private List<@Valid @NotNull OrderItemRequest> items;
}
