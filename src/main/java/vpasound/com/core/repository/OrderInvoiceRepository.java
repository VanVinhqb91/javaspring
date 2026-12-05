package vpasound.com.core.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.OrderInvoiceEntity;

public interface OrderInvoiceRepository extends JpaRepository<OrderInvoiceEntity, Long> {
    List<OrderInvoiceEntity> findAllByOrderIdOrderByCreatedAtDesc(Long orderId);
    
    Page<OrderInvoiceEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

}
