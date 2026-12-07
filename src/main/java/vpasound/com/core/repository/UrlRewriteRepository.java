package vpasound.com.core.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vpasound.com.core.entity.UrlRewriteEntity;

public interface UrlRewriteRepository extends JpaRepository<UrlRewriteEntity, Long> {

    Optional<UrlRewriteEntity> findByRequestPath(String requestPath);

    @Query("SELECT u FROM UrlRewriteEntity u WHERE " +
           "(:keyword IS NULL OR :keyword = '' OR LOWER(u.requestPath) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(u.targetPath) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY u.id DESC")
    Page<UrlRewriteEntity> searchRewrites(@Param("keyword") String keyword, Pageable pageable);
}
