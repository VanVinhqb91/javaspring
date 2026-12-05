package vpasound.com.core.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "content_news")
@Getter
@Setter
public class NewsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(length = 100)
    private String category = "TIN_TUC"; // TIN_TUC, DU_AN, KY_THUAT

    @Column(name = "thumbnail")
    private String thumbnail;

    @Column(length = 1000)
    private String summary;

    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String content;

    private String author = "Kỹ Thuật VPA Sound";

    private Integer views = 0;

    @Column(name = "is_featured")
    private Boolean isFeatured = false;

    private Integer status = 1; // 1: Enabled, 0: Disabled

    @Column(name = "seo_meta_title")
    private String seoMetaTitle;

    @Column(name = "seo_meta_description")
    private String seoMetaDescription;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
