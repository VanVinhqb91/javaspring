package vpasound.com.core.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vpasound.com.core.entity.NewsEntity;

public interface NewsRepository extends JpaRepository<NewsEntity, Long> {

    Optional<NewsEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    // Admin: Tìm kiếm theo tiêu đề & lọc chuyên mục
    @Query("SELECT n FROM NewsEntity n WHERE " +
           "(:category IS NULL OR :category = '' OR n.category = :category) AND " +
           "(:keyword IS NULL OR :keyword = '' OR LOWER(n.title) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY n.createdAt DESC")
    Page<NewsEntity> searchNews(@Param("category") String category, @Param("keyword") String keyword, Pageable pageable);

    // Frontend: Lấy tin mới nhất / nổi bật
    List<NewsEntity> findTop6ByStatusOrderByCreatedAtDesc(Integer status);
    
    List<NewsEntity> findTop4ByStatusOrderByIsFeaturedDescCreatedAtDesc(Integer status);

}
