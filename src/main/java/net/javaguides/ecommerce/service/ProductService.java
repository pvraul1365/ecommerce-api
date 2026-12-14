package net.javaguides.ecommerce.service;

import lombok.RequiredArgsConstructor;
import net.javaguides.ecommerce.dto.ProductRequest;
import net.javaguides.ecommerce.dto.ProductResponse;
import net.javaguides.ecommerce.entity.Category;
import net.javaguides.ecommerce.entity.Product;
import net.javaguides.ecommerce.exception.DuplicateResourceException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.repository.CategoryRepository;
import net.javaguides.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts(Long categoryId, boolean activeOnly) {
        List<Product> products;
        if (categoryId != null) {
            products = activeOnly
                    ? productRepository.findByCategoryIdAndActiveTrueOrderByIdAsc(categoryId)
                    : productRepository.findByCategoryIdOrderByIdAsc(categoryId);
        } else {
            products = activeOnly
                    ? productRepository.findByActiveTrueOrderByIdAsc()
                    : productRepository.findAllByOrderByIdAsc();
        }
        return products.stream().map(ProductResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return ProductResponse.fromEntity(findProduct(id));
    }

    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateResourceException("Product", "sku", request.getSku());
        }

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .sku(request.getSku())
                .stockQuantity(request.getStockQuantity())
                .active(request.getActive() == null || request.getActive())
                .category(findCategory(request.getCategoryId()))
                .build();
        return ProductResponse.fromEntity(productRepository.save(product));
    }

    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findProduct(id);
        if (!product.getSku().equals(request.getSku()) && productRepository.existsBySku(request.getSku())) {
            throw new DuplicateResourceException("Product", "sku", request.getSku());
        }

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setSku(request.getSku());
        product.setStockQuantity(request.getStockQuantity());
        if (request.getActive() != null) {
            product.setActive(request.getActive());
        }
        product.setCategory(findCategory(request.getCategoryId()));
        return ProductResponse.fromEntity(productRepository.saveAndFlush(product));
    }

    /**
     * Soft delete: the product is deactivated, not removed, because past
     * order items still reference it.
     */
    public void deleteProduct(Long id) {
        findProduct(id).setActive(false);
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }
}
