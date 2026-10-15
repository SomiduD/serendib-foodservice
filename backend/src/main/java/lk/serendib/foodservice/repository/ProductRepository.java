package lk.serendib.foodservice.repository;

import lk.serendib.foodservice.domain.Product;
import lk.serendib.foodservice.domain.ProductCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    @Query("""
            SELECT p FROM Product p
            WHERE p.active = true
              AND (:category IS NULL OR p.category = :category)
              AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(p.sku) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
            ORDER BY p.name ASC
            """)
    Page<Product> searchActiveProducts(
            @Param("category") ProductCategory category,
            @Param("search") String search,
            Pageable pageable
    );
}
