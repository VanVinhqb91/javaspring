package vpasound.com.core.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "catalog_product_reviews")
@Getter
@Setter
public class ProductReviewEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    // Nếu là câu trả lời của Kỹ thuật viên -> lưu ID bình luận của khách
    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "customer_name", nullable = false)
    private String customerName;

    @Column(name = "customer_phone")
    private String customerPhone;

    // Số sao đánh giá (1 -> 5). Nếu là Admin trả lời thì để null
    @Column(name = "rating")
    private Integer rating;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    // Đánh dấu đã mua hàng tại VPA Sound (true = hiện badge xanh)
    @Column(name = "is_verified_buyer")
    private Boolean isVerifiedBuyer = false;

    // Đánh dấu phản hồi chính thức từ Kỹ thuật viên VPA Sound
    @Column(name = "is_admin_reply")
    private Boolean isAdminReply = false;

    // 1: Hiển thị, 0: Chờ duyệt / Ẩn
    @Column(name = "status")
    private Integer status = 1;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // Danh sách câu trả lời của Kỹ thuật viên nằm dưới bình luận này
    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "parent_id", referencedColumnName = "id", insertable = false, updatable = false)
    @OrderBy("id ASC")
    private List<ProductReviewEntity> replies = new ArrayList<>();
    
 // Thêm vào bên trong ProductReviewEntity.java
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", insertable = false, updatable = false)
    private ProductEntity product;

    // Helper lấy 1 chữ cái đầu làm Avatar (VD: "Anh Tuấn Hoàng" -> "H")
    @Transient
    @JsonIgnore
    public String getAvatarInitials() {
        if (this.customerName == null || this.customerName.isBlank()) {
            return "V";
        }
        String[] parts = this.customerName.trim().split("\\s+");
        String firstName = parts[parts.length - 1]; // Lấy từ cuối cùng (Tên)
        return firstName.substring(0, 1).toUpperCase();
    }
}
