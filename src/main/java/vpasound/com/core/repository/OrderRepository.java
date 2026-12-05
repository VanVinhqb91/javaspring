package vpasound.com.core.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vpasound.com.core.entity.OrderEntity;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    Optional<OrderEntity> findByOrderCode(Integer orderCode);

    @Query("SELECT o FROM OrderEntity o WHERE " +
           "(:status IS NULL OR :status = '' OR o.status = :status) AND " +
           "(:keyword IS NULL OR :keyword = '' OR CAST(o.orderCode AS string) LIKE %:keyword% OR LOWER(o.receiverName) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY o.createdAt DESC")
    Page<OrderEntity> searchOrders(@Param("status") String status, @Param("keyword") String keyword, Pageable pageable);
}
