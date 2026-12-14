package net.javaguides.ecommerce.repository;

import jakarta.persistence.LockModeType;
import net.javaguides.ecommerce.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Locks the rows (SELECT ... FOR UPDATE) so concurrent orders cannot oversell stock.
     * Ordered by id so every transaction locks in the same order, which avoids deadlocks.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids ORDER BY p.id")
    List<Product> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsByCategoryId(Long categoryId);

    @EntityGraph(attributePaths = "category")
    List<Product> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "category")
    List<Product> findByActiveTrueOrderByIdAsc();

    @EntityGraph(attributePaths = "category")
    List<Product> findByCategoryIdOrderByIdAsc(Long categoryId);

    @EntityGraph(attributePaths = "category")
    List<Product> findByCategoryIdAndActiveTrueOrderByIdAsc(Long categoryId);
}
