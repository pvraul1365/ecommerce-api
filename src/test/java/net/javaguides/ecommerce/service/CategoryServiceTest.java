package net.javaguides.ecommerce.service;

import net.javaguides.ecommerce.dto.CategoryRequest;
import net.javaguides.ecommerce.dto.CategoryResponse;
import net.javaguides.ecommerce.entity.Category;
import net.javaguides.ecommerce.exception.BusinessRuleException;
import net.javaguides.ecommerce.exception.DuplicateResourceException;
import net.javaguides.ecommerce.exception.ResourceNotFoundException;
import net.javaguides.ecommerce.repository.CategoryRepository;
import net.javaguides.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    private static final Long CATEGORY_ID = 1L;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void should_createCategoryWithGeneratedSlug_when_slugIsBlank() {
        // Arrange
        CategoryRequest request = CategoryRequest.builder().name("Home & Kitchen").build();
        when(categoryRepository.existsByName("Home & Kitchen")).thenReturn(false);
        when(categoryRepository.existsBySlug("home-kitchen")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CategoryResponse response = categoryService.createCategory(request);

        // Assert
        assertThat(response.getName()).isEqualTo("Home & Kitchen");
        assertThat(response.getSlug()).isEqualTo("home-kitchen");
    }

    @Test
    void should_throwDuplicateResourceException_when_categoryNameExists() {
        // Arrange
        CategoryRequest request = CategoryRequest.builder().name("Books").build();
        when(categoryRepository.existsByName("Books")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> categoryService.createCategory(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Category already exists with name: Books");
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void should_throwDuplicateResourceException_when_categorySlugExists() {
        // Arrange
        CategoryRequest request = CategoryRequest.builder().name("Book Store").slug("books").build();
        when(categoryRepository.existsByName("Book Store")).thenReturn(false);
        when(categoryRepository.existsBySlug("books")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> categoryService.createCategory(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Category already exists with slug: books");
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void should_throwResourceNotFoundException_when_categoryDoesNotExist() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> categoryService.getCategory(CATEGORY_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found with id: 1");
    }

    @Test
    void should_throwDuplicateResourceException_when_renamingToExistingName() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category()));
        when(categoryRepository.existsByName("Clothing")).thenReturn(true);
        CategoryRequest request = CategoryRequest.builder().name("Clothing").slug("books").build();

        // Act & Assert
        assertThatThrownBy(() -> categoryService.updateCategory(CATEGORY_ID, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Category already exists with name: Clothing");
    }

    @Test
    void should_updateCategory_when_nameIsUnchanged() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category()));
        when(categoryRepository.saveAndFlush(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));
        CategoryRequest request = CategoryRequest.builder()
                .name("Books").slug("books").description("Updated description").build();

        // Act
        CategoryResponse response = categoryService.updateCategory(CATEGORY_ID, request);

        // Assert
        assertThat(response.getDescription()).isEqualTo("Updated description");
    }

    @Test
    void should_throwBusinessRuleException_when_deletingCategoryWithProducts() {
        // Arrange
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category()));
        when(productRepository.existsByCategoryId(CATEGORY_ID)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> categoryService.deleteCategory(CATEGORY_ID))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Category Books still has products");
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void should_deleteCategory_when_categoryHasNoProducts() {
        // Arrange
        Category category = category();
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category));
        when(productRepository.existsByCategoryId(CATEGORY_ID)).thenReturn(false);

        // Act
        categoryService.deleteCategory(CATEGORY_ID);

        // Assert
        verify(categoryRepository).delete(category);
    }

    private static Category category() {
        return Category.builder().id(CATEGORY_ID).name("Books").slug("books").build();
    }
}
