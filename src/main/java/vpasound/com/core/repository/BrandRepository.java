package vpasound.com.core.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vpasound.com.core.entity.BrandEntity;

public interface BrandRepository extends JpaRepository<BrandEntity, Integer>{
	Optional<BrandEntity> findBySlug(String slug);
	
	// Lấy toàn bộ thương hiệu đang hiển thị (status = 1), sắp xếp theo thứ tự orderBy
	@Query("SELECT b FROM BrandEntity b WHERE b.status = :status ORDER BY b.orderBy ASC, b.name ASC")
    List<BrandEntity> findAllByStatusOrderByOrderByAscNameAsc(@Param("status") Integer status);
}
