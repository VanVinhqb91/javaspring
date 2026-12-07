package vpasound.com.core.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "catalog_search_keywords")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CatalogSearchKeywordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "keyword", nullable = false, length = 255)
    private String keyword;

    @Column(name = "normalized_keyword", nullable = false, unique = true, length = 255)
    private String normalizedKeyword;

    @Column(name = "search_count", nullable = false)
    @Builder.Default
    private Integer searchCount = 1;

    @Column(name = "last_result_count", nullable = false)
    @Builder.Default
    private Integer lastResultCount = 0;

    @Column(name = "redirect_url", length = 500)
    private String redirectUrl;

    @Column(name = "display_in_suggested", nullable = false)
    @Builder.Default
    private Boolean displayInSuggested = true;

    @Column(name = "last_searched_at")
    @Builder.Default
    private LocalDateTime lastSearchedAt = LocalDateTime.now();
}
