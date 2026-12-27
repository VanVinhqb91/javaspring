package vpasound.com.core.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "marketing_facebook_video_queue")
public class FbVideoQueueEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "video_title", length = 255)
    private String videoTitle;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "drive_url", nullable = false, length = 1000)
    private String driveUrl;

    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

    @Column(name = "status", length = 20, nullable = false)
    private String status = "PENDING"; // PENDING, POSTED, FAILED

    @Column(name = "fb_video_id", length = 100)
    private String fbVideoId;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "posted_at")
    private LocalDateTime postedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
