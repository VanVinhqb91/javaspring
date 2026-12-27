package vpasound.com.core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.transaction.Transactional;
import vpasound.com.core.entity.FbVideoQueueEntity;
import java.util.List;

public interface FbVideoQueueRepository extends JpaRepository<FbVideoQueueEntity, Long> {
    List<FbVideoQueueEntity> findByStatusOrderByScheduledAtAsc(String status);
    List<FbVideoQueueEntity> findByStatusInOrderByPostedAtDesc(List<String> statuses);
    
    @Modifying
    @Transactional
    @Query("DELETE FROM FbVideoQueueEntity q WHERE q.id = :id AND q.status IN ('POSTED', 'FAILED')")
    int deleteHistoryItemById(@Param("id") Long id);
}
