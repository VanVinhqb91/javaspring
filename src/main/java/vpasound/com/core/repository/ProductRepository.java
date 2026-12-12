package vpasound.com.core.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.transaction.Transactional;
import vpasound.com.core.entity.ProductEntity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;


public interface ProductRepository extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity>{
	
	Page<ProductEntity> findByStatus(Integer status, Pageable pageable);
	
	Page<ProductEntity> findByNameContaining(String name, Pageable pageable);
	
	@Modifying
    @Transactional
	@Query(value = "UPDATE catalog_products SET status = 1 WHERE status = 0", nativeQuery = true)
	public int updateProductStatusFromZeroToOne();
	
	public Optional<ProductEntity> findBySlug(String slug);
	
	boolean existsBySlug(String slug);
	
    @EntityGraph(attributePaths = {"brand"})
	List<ProductEntity> findTop10ByOrderByQtySoldDesc();
    
    Optional<ProductEntity> findBySku(String sku);
    
    @EntityGraph(attributePaths = {"brand"})
    List<ProductEntity> findTop5ByCategoryIdAndIdNotAndStatus(Integer categoryId, Long id, Integer status);

    @EntityGraph(attributePaths = {"brand"})
    Page<ProductEntity> findAll(Specification<ProductEntity> spec, Pageable pageable);
    
    @EntityGraph(attributePaths = {"brand"})
    Page<ProductEntity> findAllByCategoryIdInAndStatus(Collection<Integer> categoryIds, Integer status, Pageable pageable);
    
    @EntityGraph(attributePaths = {"brand"})
    Page<ProductEntity> findAllByStatus(Integer status, Pageable pageable);

    @EntityGraph(attributePaths = {"brand", "attributeValues", "attributeValues.attribute"})
    @Query("SELECT p FROM ProductEntity p WHERE p.brandId = :brandId AND p.status = 1 " +
           "AND (:minPrice IS NULL OR p.price >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.price <= :maxPrice)")
    Page<ProductEntity> findProductsByBrandFilter(
            @Param("brandId") Integer brandId,
            @Param("minPrice") Integer minPrice,
            @Param("maxPrice") Integer maxPrice,
            Pageable pageable
    );
    
    
    // Search tu khoa tim kiem
    @EntityGraph(attributePaths = {"brand", "attributeValues", "attributeValues.attribute"})
    @Query("SELECT p FROM ProductEntity p LEFT JOIN p.brand b WHERE p.status = 1 " +
           "AND (:keyword IS NULL OR :keyword = '' " +
           "     OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND (:minPrice IS NULL OR p.price >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.price <= :maxPrice)")
    Page<ProductEntity> searchFrontendProducts(
            @Param("keyword") String keyword,
            @Param("minPrice") Integer minPrice,
            @Param("maxPrice") Integer maxPrice,
            Pageable pageable
    );
    
    // Count product show Category Home page
    long countByStatus(Integer status);
    
    // List 7 product Home page
    @EntityGraph(attributePaths = {"brand", "attributeValues", "attributeValues.attribute"})
    List<ProductEntity> findTop7ByBrandIdAndStatusOrderByIdDesc(Integer brandId, Integer status);
    
 // List 8 product Home page
    @EntityGraph(attributePaths = {"brand", "attributeValues", "attributeValues.attribute"})
    List<ProductEntity> findTop8ByBrandIdAndStatusOrderByIdDesc(Integer brandId, Integer status);

    // Lấy tối đa 9 sản phẩm thuộc danh mục cha HOẶC các danh mục con của nó
    @EntityGraph(attributePaths = {"brand", "attributeValues", "attributeValues.attribute"})
    @Query("SELECT p FROM ProductEntity p WHERE p.status = 1 AND p.categoryId IN :categoryIds ORDER BY p.id DESC")
    List<ProductEntity> findTop9ByCategoryIds(@Param("categoryIds") List<Integer> categoryIds, Pageable pageable);
    
    // Cong don views cua product_id khi Kafka consumer lay ve de luu database
    @Modifying
    @Transactional
    @Query("UPDATE ProductEntity p SET p.views = COALESCE(p.views, 0) + :count WHERE p.id = :productId")
    void incrementProductViews(@Param("productId") Long productId, @Param("count") int count);

}
