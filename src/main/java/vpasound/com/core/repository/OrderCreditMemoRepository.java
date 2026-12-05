package vpasound.com.core.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.OrderCreditMemoEntity;

public interface OrderCreditMemoRepository extends JpaRepository<OrderCreditMemoEntity, Long> {
    List<OrderCreditMemoEntity> findAllByOrderIdOrderByCreatedAtDesc(Long orderId);
    
    Page<OrderCreditMemoEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

}
