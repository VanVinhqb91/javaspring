package vpasound.com.core.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "content_videos_youtube")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoYoutubeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "youtube_id", nullable = false, length = 50)
    private String youtubeId;

    @Column(length = 20)
    @Builder.Default
    private String duration = "10:00";

    @Column(name = "order_by", nullable = false)
    @Builder.Default
    private Integer orderBy = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer status = 1;

    // Tự động trả về URL ảnh bìa chất lượng cao từ YouTube
    public String getThumbnailUrl() {
        return "https://i.ytimg.com/vi/" + this.youtubeId + "/default.jpg";
    }
}
