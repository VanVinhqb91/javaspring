package vpasound.com.core.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vpasound.com.core.entity.CatalogSearchKeywordEntity;

public interface CatalogSearchKeywordRepository extends JpaRepository<CatalogSearchKeywordEntity, Long> {

    Optional<CatalogSearchKeywordEntity> findByNormalizedKeyword(String normalizedKeyword);

    List<CatalogSearchKeywordEntity> findTop10ByDisplayInSuggestedTrueAndLastResultCountGreaterThanOrderBySearchCountDesc(Integer minResultCount);

    @Query("SELECT k FROM CatalogSearchKeywordEntity k WHERE " +
           "(:keyword IS NULL OR :keyword = '' OR LOWER(k.keyword) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
           "(:filterType = 'ALL' OR (:filterType = 'ZERO' AND k.lastResultCount = 0) OR (:filterType = 'HAS_RESULT' AND k.lastResultCount > 0)) " +
           "ORDER BY k.searchCount DESC, k.lastSearchedAt DESC")
    Page<CatalogSearchKeywordEntity> searchAdminKeywords(
            @Param("keyword") String keyword,
            @Param("filterType") String filterType,
            Pageable pageable
    );

    @Query("SELECT COALESCE(SUM(k.searchCount), 0) FROM CatalogSearchKeywordEntity k")
    Long getTotalSearchHits();

    long countByLastResultCount(Integer resultCount);
    
    @Modifying
    @Query(value = "INSERT INTO catalog_search_keywords (keyword, normalized_keyword, search_count, last_result_count, display_in_suggested, last_searched_at) " +
                   "VALUES (:keyword, :normalizedKeyword, 1, :resultCount, 1, NOW()) " +
                   "ON DUPLICATE KEY UPDATE " +
                   "search_count = search_count + 1, " +
                   "last_result_count = :resultCount, " +
                   "last_searched_at = NOW()", nativeQuery = true)
    void upsertSearchKeyword(
            @Param("keyword") String keyword,
            @Param("normalizedKeyword") String normalizedKeyword,
            @Param("resultCount") int resultCount
    );

}
