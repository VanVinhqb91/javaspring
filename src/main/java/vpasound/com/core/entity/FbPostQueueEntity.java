package vpasound.com.core.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "marketing_facebook_post_queue")
@Getter
@Setter
public class FbPostQueueEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", insertable = false, updatable = false)
    private ProductEntity product;

    @Column(name = "custom_caption", columnDefinition = "TEXT", nullable = false)
    private String customCaption;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "status", nullable = false)
    private String status = "PENDING"; // PENDING, POSTED, FAILED

    @Column(name = "fb_post_id")
    private String fbPostId;

    @Column(name = "posted_at")
    private LocalDateTime postedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

}
