package vpasound.com.core.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;


@Entity
@Table(name = "catalog_product_media")
@Getter
@Setter
public class ProductMediaEntity {

	 @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "media_type", nullable = false)
    private String mediaType; // "IMAGE" hoặc "YOUTUBE"

    @Column(name = "media_url", nullable = false)
    private String mediaUrl;

    @Column(name = "youtube_id")
    private String youtubeId;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    // Trả về URL ảnh thumbnail nhỏ bên dưới (Nếu là YouTube tự lấy ảnh bìa HD từ YouTube)
    @Transient
    public String getThumbnailUrl() {
        if ("YOUTUBE".equalsIgnoreCase(this.mediaType) && this.youtubeId != null && !this.youtubeId.isBlank()) {
            return "https://youtube.com" + this.youtubeId + "/hqdefault.jpg";
        }
        return this.mediaUrl;
    }
}