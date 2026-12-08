package vpasound.com.core.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.QuoteRequestEntity;

public interface QuoteRequestRepository extends JpaRepository<QuoteRequestEntity, Long> {
    Page<QuoteRequestEntity> findAllByOrderByIdDesc(Pageable pageable);
    Page<QuoteRequestEntity> findAllByStatusOrderByIdDesc(String status, Pageable pageable);
    long countByStatus(String status);
}
