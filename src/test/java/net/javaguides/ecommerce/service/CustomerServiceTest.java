package net.javaguides.ecommerce.service;

import net.javaguides.ecommerce.dto.CustomerRequest;
import net.javaguides.ecommerce.dto.CustomerResponse;
import net.javaguides.ecommerce.entity.Customer;
import net.javaguides.ecommerce.exception.BusinessRuleException;
import net.javaguides.ecommerce.exception.DuplicateResourceException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.repository.CustomerRepository;
import net.javaguides.ecommerce.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    private static final Long CUSTOMER_ID = 1L;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void should_registerCustomer_when_emailIsNew() {
        // Arrange
        when(customerRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CustomerResponse response = customerService.createCustomer(request("new@example.com"));

        // Assert
        assertThat(response.getEmail()).isEqualTo("new@example.com");
        assertThat(response.getFirstName()).isEqualTo("John");
    }

    @Test
    void should_throwDuplicateResourceException_when_emailIsAlreadyRegistered() {
        // Arrange
        when(customerRepository.existsByEmail("john.doe@example.com")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> customerService.createCustomer(request("john.doe@example.com")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Customer already exists with email: john.doe@example.com");
        verify(customerRepository, never()).save(any());
    }

    @Test
    void should_throwDuplicateResourceException_when_updatingToAnotherCustomersEmail() {
        // Arrange
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));
        when(customerRepository.existsByEmail("jane.smith@example.com")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> customerService.updateCustomer(CUSTOMER_ID, request("jane.smith@example.com")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Customer already exists with email: jane.smith@example.com");
    }

    @Test
    void should_updateCustomer_when_emailOnlyChangesCase() {
        // Arrange
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));

        // Act
        CustomerResponse response = customerService.updateCustomer(CUSTOMER_ID, request("John.Doe@Example.com"));

        // Assert
        assertThat(response.getEmail()).isEqualTo("John.Doe@Example.com");
        verify(customerRepository, never()).existsByEmail(anyString());
    }

    @Test
    void should_throwResourceNotFoundException_when_customerDoesNotExist() {
        // Arrange
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> customerService.getCustomer(CUSTOMER_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Customer not found with id: 1");
    }

    @Test
    void should_throwBusinessRuleException_when_deletingCustomerWithOrders() {
        // Arrange
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));
        when(orderRepository.existsByCustomerId(CUSTOMER_ID)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> customerService.deleteCustomer(CUSTOMER_ID))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Customer john.doe@example.com has orders and cannot be deleted");
        verify(customerRepository, never()).delete(any());
    }

    @Test
    void should_deleteCustomer_when_customerHasNoOrders() {
        // Arrange
        Customer customer = customer();
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        when(orderRepository.existsByCustomerId(CUSTOMER_ID)).thenReturn(false);

        // Act
        customerService.deleteCustomer(CUSTOMER_ID);

        // Assert
        verify(customerRepository).delete(customer);
    }

    private static CustomerRequest request(String email) {
        return CustomerRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .email(email)
                .phone("+1-202-555-0101")
                .address("123 Maple Street, Springfield")
                .build();
    }

    private static Customer customer() {
        return Customer.builder()
                .id(CUSTOMER_ID)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .build();
    }
}
