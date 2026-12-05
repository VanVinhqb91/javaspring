package vpasound.com.core.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vpasound.com.core.entity.ProductReviewEntity;

public interface ProductReviewRepository extends JpaRepository<ProductReviewEntity, Long> {

    // Lấy danh sách bình luận gốc (parentId IS NULL) đang hiển thị (status = 1), mới nhất lên đầu
    List<ProductReviewEntity> findAllByProductIdAndParentIdIsNullAndStatusOrderByCreatedAtDesc(Long productId, Integer status);

    // Tính điểm sao trung bình của sản phẩm
    @Query("SELECT AVG(r.rating) FROM ProductReviewEntity r WHERE r.productId = :productId AND r.parentId IS NULL AND r.status = 1 AND r.rating IS NOT NULL")
    Double getAverageRatingByProductId(@Param("productId") Long productId);
    
 // Admin: Lấy tất cả bình luận gốc của khách hàng (phân trang, mới nhất lên đầu)
    Page<ProductReviewEntity> findAllByParentIdIsNullOrderByCreatedAtDesc(Pageable pageable);
}
