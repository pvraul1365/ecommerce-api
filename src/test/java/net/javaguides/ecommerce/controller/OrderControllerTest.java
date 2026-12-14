package net.javaguides.ecommerce.controller;

import net.javaguides.ecommerce.dto.OrderRequest;
import net.javaguides.ecommerce.dto.OrderResponse;
import net.javaguides.ecommerce.entity.OrderStatus;
import net.javaguides.ecommerce.exception.BusinessRuleException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.service.OrderService;
import net.javaguides.ecommerce.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Boot 4 removed @MockBean; @MockitoBean is its replacement. */
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String VALID_ORDER = """
            {
              "customerId": 1,
              "shippingAddress": "123 Maple Street",
              "paymentMethod": "UPI",
              "items": [ { "productId": 1, "quantity": 2 } ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void should_return201_when_orderIsValid() throws Exception {
        // Arrange
        OrderResponse response = OrderResponse.builder()
                .id(1L).orderNumber("ORD-ABCD1234").status(OrderStatus.PENDING).build();
        when(orderService.placeOrder(any(OrderRequest.class))).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(VALID_ORDER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value("ORD-ABCD1234"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void should_return400WithAllFieldErrors_when_orderIsInvalid() throws Exception {
        // Arrange
        String invalidOrder = """
                { "shippingAddress": "", "items": [] }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(invalidOrder))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.shippingAddress").exists())
                .andExpect(jsonPath("$.errors.paymentMethod").exists())
                .andExpect(jsonPath("$.errors.items").exists());
    }

    @Test
    void should_return422_when_businessRuleIsBroken() throws Exception {
        // Arrange
        when(orderService.updateStatus(eq(1L), eq(OrderStatus.SHIPPED)))
                .thenThrow(new BusinessRuleException("Cannot change order ORD-1 from PENDING to SHIPPED"));

        // Act & Assert
        mockMvc.perform(patch("/api/v1/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"status\": \"SHIPPED\" }"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Cannot change order ORD-1 from PENDING to SHIPPED"))
                .andExpect(jsonPath("$.path").value("/api/v1/orders/1/status"));
    }

    @Test
    void should_return404_when_orderDoesNotExist() throws Exception {
        // Arrange
        when(orderService.getOrder(99L)).thenThrow(new ResourceNotFoundException("Order", 99L));

        // Act & Assert
        mockMvc.perform(get("/api/v1/orders/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Order not found with id: 99"));
    }

    @Test
    void should_return400_when_statusValueIsUnknown() throws Exception {
        // Arrange
        String unknownStatus = "{ \"status\": \"LOST\" }";

        // Act & Assert
        mockMvc.perform(patch("/api/v1/orders/1/status").contentType(MediaType.APPLICATION_JSON).content(unknownStatus))
                .andExpect(status().isBadRequest());
    }
}
