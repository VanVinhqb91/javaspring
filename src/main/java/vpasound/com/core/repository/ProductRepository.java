package vpasound.com.core.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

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
    
    @EntityGraph(attributePaths = {"brand"})
    List<ProductEntity> findTop5ByCategoryIdAndIdNotAndStatus(Integer categoryId, Long id, Integer status);

    @EntityGraph(attributePaths = {"brand"})
    Page<ProductEntity> findAll(Specification<ProductEntity> spec, Pageable pageable);
    
    @EntityGraph(attributePaths = {"brand"})
    Page<ProductEntity> findAllByCategoryIdInAndStatus(Collection<Integer> categoryIds, Integer status, Pageable pageable);
    
    @EntityGraph(attributePaths = {"brand"})
    Page<ProductEntity> findAllByStatus(Integer status, Pageable pageable);

}
