package vpasound.com.core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.transaction.Transactional;
import vpasound.com.core.entity.FbPostQueueEntity;
import java.util.List;
import java.util.Set;

public interface FbPostQueueRepository extends JpaRepository<FbPostQueueEntity, Long> {

	List<FbPostQueueEntity> findByStatusOrderByScheduledAtAsc(String status);

    List<FbPostQueueEntity> findTop50ByStatusInOrderByPostedAtDescIdDesc(List<String> statuses);

    @Query("SELECT DISTINCT q.productId FROM FbPostQueueEntity q WHERE q.status IN ('PENDING', 'POSTED')")
    Set<Long> findAllQueuedOrPostedProductIds();
    
    @Modifying
    @Transactional
    @Query("DELETE FROM FbPostQueueEntity q WHERE q.id = :id AND q.status IN ('POSTED', 'FAILED')")
    int deleteHistoryItemById(@Param("id") Long id);
}
