package vpasound.com.core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import vpasound.com.core.entity.ProductMediaEntity;

import java.util.List;

public interface ProductMediaRepository extends JpaRepository<ProductMediaEntity, Long> {

    // Lấy toàn bộ ảnh/video của sản phẩm theo thứ tự hiển thị
    List<ProductMediaEntity> findByProductIdOrderBySortOrderAscIdAsc(Long productId);

    // Xóa toàn bộ media cũ của sản phẩm trước khi lưu danh sách mới
    @Modifying
    @Transactional
    @Query("DELETE FROM ProductMediaEntity pm WHERE pm.productId = :productId")
    void deleteByProductId(@Param("productId") Long productId);
}
