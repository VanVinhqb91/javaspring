package vpasound.com.core.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.OrderItemEntity;

public interface OrderItemRepository extends JpaRepository<OrderItemEntity, Long> {
    List<OrderItemEntity> findAllByOrderId(Integer orderId);
}
