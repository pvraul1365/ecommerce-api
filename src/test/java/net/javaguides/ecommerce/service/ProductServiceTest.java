package net.javaguides.ecommerce.service;

import net.javaguides.ecommerce.dto.ProductRequest;
import net.javaguides.ecommerce.dto.ProductResponse;
import net.javaguides.ecommerce.entity.Category;
import net.javaguides.ecommerce.entity.Product;
import net.javaguides.ecommerce.exception.DuplicateResourceException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.repository.CategoryRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final Long PRODUCT_ID = 1L;
    private static final Long CATEGORY_ID = 2L;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void should_createActiveProduct_when_activeIsNotGiven() {
        // Arrange
        when(productRepository.existsBySku("ELEC-MOU-001")).thenReturn(false);
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category()));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        ProductResponse response = productService.createProduct(request("ELEC-MOU-001"));

        // Assert
        assertThat(response.getActive()).isTrue();
        assertThat(response.getCategoryName()).isEqualTo("Electronics");
        assertThat(response.getPrice()).isEqualByComparingTo("24.99");
    }

    @Test
    void should_throwDuplicateResourceException_when_skuExists() {
        // Arrange
        when(productRepository.existsBySku("ELEC-MOU-001")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> productService.createProduct(request("ELEC-MOU-001")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Product already exists with sku: ELEC-MOU-001");
        verify(productRepository, never()).save(any());
    }

    @Test
    void should_throwResourceNotFoundException_when_categoryDoesNotExist() {
        // Arrange
        when(productRepository.existsBySku("ELEC-MOU-001")).thenReturn(false);
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> productService.createProduct(request("ELEC-MOU-001")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found with id: 2");
        verify(productRepository, never()).save(any());
    }

    @Test
    void should_throwDuplicateResourceException_when_updatingToAnotherProductsSku() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product()));
        when(productRepository.existsBySku("ELEC-KEY-002")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> productService.updateProduct(PRODUCT_ID, request("ELEC-KEY-002")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Product already exists with sku: ELEC-KEY-002");
    }

    @Test
    void should_updateProduct_when_skuIsUnchanged() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product()));
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category()));
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        ProductRequest request = request("ELEC-MOU-001");
        request.setStockQuantity(500);

        // Act
        ProductResponse response = productService.updateProduct(PRODUCT_ID, request);

        // Assert
        assertThat(response.getStockQuantity()).isEqualTo(500);
    }

    @Test
    void should_deactivateProduct_when_productIsDeleted() {
        // Arrange
        Product product = product();
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

        // Act
        productService.deleteProduct(PRODUCT_ID);

        // Assert
        assertThat(product.getActive()).isFalse();
        verify(productRepository, never()).delete(any());
    }

    @Test
    void should_returnOnlyActiveProductsOfCategory_when_bothFiltersAreGiven() {
        // Arrange
        when(productRepository.findByCategoryIdAndActiveTrueOrderByIdAsc(CATEGORY_ID)).thenReturn(List.of(product()));

        // Act
        List<ProductResponse> products = productService.getProducts(CATEGORY_ID, true);

        // Assert
        assertThat(products).extracting(ProductResponse::getSku).containsExactly("ELEC-MOU-001");
    }

    @Test
    void should_throwResourceNotFoundException_when_productDoesNotExist() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> productService.getProduct(PRODUCT_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found with id: 1");
    }

    private static ProductRequest request(String sku) {
        return ProductRequest.builder()
                .name("Wireless Mouse")
                .price(new BigDecimal("24.99"))
                .sku(sku)
                .stockQuantity(150)
                .categoryId(CATEGORY_ID)
                .build();
    }

    private static Category category() {
        return Category.builder().id(CATEGORY_ID).name("Electronics").slug("electronics").build();
    }

    private static Product product() {
        return Product.builder()
                .id(PRODUCT_ID)
                .name("Wireless Mouse")
                .price(new BigDecimal("24.99"))
                .sku("ELEC-MOU-001")
                .stockQuantity(150)
                .active(true)
                .category(category())
                .build();
    }
}
