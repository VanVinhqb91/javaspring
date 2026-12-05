package vpasound.com.core.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.OrderStatusHistoryEntity;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistoryEntity, Long> {
    // Lấy toàn bộ lịch sử của đơn hàng, mới nhất xếp lên trên
    List<OrderStatusHistoryEntity> findAllByOrderIdOrderByCreatedAtDesc(Long orderId);
}
