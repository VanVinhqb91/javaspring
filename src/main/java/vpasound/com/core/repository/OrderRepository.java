package vpasound.com.core.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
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
    
    @Query("SELECT o FROM OrderEntity o WHERE o.receiverEmail = :email OR (:phone IS NOT NULL AND :phone <> '' AND o.receiverPhone = :phone) ORDER BY o.id DESC")
    List<OrderEntity> findCustomerOrders(@Param("email") String email, @Param("phone") String phone);
    
    @EntityGraph(attributePaths = {"items", "items.product"})
    @Query("SELECT o FROM OrderEntity o WHERE o.userId = :userId " +
           "OR (:email IS NOT NULL AND :email <> '' AND o.receiverEmail = :email) " +
           "OR (:phone IS NOT NULL AND :phone <> '' AND o.receiverPhone = :phone) " +
           "ORDER BY o.id DESC")
    List<OrderEntity> findCustomerOrdersWithItems(
            @Param("userId") Integer userId,
            @Param("email") String email,
            @Param("phone") String phone
    );

}
