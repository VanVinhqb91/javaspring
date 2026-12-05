package vpasound.com.core.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.OrderShipmentEntity;

public interface OrderShipmentRepository extends JpaRepository<OrderShipmentEntity, Long> {
    List<OrderShipmentEntity> findAllByOrderIdOrderByCreatedAtDesc(Long orderId);
    
    Page<OrderShipmentEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

}
