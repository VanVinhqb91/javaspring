package vpasound.com.core.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "marketing_url_rewrites")
@Getter
@Setter
public class UrlRewriteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType = "custom"; // custom, product, category, brand, cms-page

    @Column(name = "request_path", nullable = false, unique = true, length = 255)
    private String requestPath;

    @Column(name = "target_path", nullable = false, length = 500)
    private String targetPath;

    @Column(name = "redirect_type", nullable = false)
    private Integer redirectType = 301; // 301, 302, hoặc 0 (No Redirect - Rewrite nội bộ)

    @Column(length = 500)
    private String description;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
