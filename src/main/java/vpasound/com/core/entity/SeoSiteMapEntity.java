package vpasound.com.core.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "marketing_seo_sitemap")
@Getter
@Setter
public class SeoSiteMapEntity {
	@Id
    private Integer id = 1;

    @Column(name = "product_priority", length = 10)
    private String productPriority = "0.9";

    @Column(name = "product_changefreq", length = 20)
    private String productChangefreq = "weekly";

    @Column(name = "category_priority", length = 10)
    private String categoryPriority = "0.85";

    @Column(name = "category_changefreq", length = 20)
    private String categoryChangefreq = "daily";

    @Column(name = "brand_priority", length = 10)
    private String brandPriority = "0.8";

    @Column(name = "brand_changefreq", length = 20)
    private String brandChangefreq = "weekly";

    @Column(name = "news_priority", length = 10)
    private String newsPriority = "0.75";

    @Column(name = "news_changefreq", length = 20)
    private String newsChangefreq = "monthly";

    @Column(name = "robots_content", columnDefinition = "TEXT")
    private String robotsContent;

    @Column(name = "total_urls")
    private Integer totalUrls = 0;

    @Column(name = "last_generated_at")
    private LocalDateTime lastGeneratedAt;
}
