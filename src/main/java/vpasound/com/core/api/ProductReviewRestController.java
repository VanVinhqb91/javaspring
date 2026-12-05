package vpasound.com.core.api;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.ProductReviewEntity;
import vpasound.com.core.repository.ProductReviewRepository;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ProductReviewRestController {

    private final ProductReviewRepository reviewRepository;

    @PostMapping("/add")
    public ResponseEntity<Map<String, Object>> addReview(
            @RequestParam Long productId,
            @RequestParam String customerName,
            @RequestParam(required = false) String customerPhone,
            @RequestParam(defaultValue = "5") Integer rating,
            @RequestParam String content
    ) {
        ProductReviewEntity review = new ProductReviewEntity();
        review.setProductId(productId);
        review.setCustomerName(customerName.trim());
        review.setCustomerPhone(customerPhone != null ? customerPhone.trim() : "");
        review.setRating(Math.min(5, Math.max(1, rating)));
        review.setContent(content.trim());
        review.setIsVerifiedBuyer(false);
        review.setIsAdminReply(false);
        review.setStatus(1); // Hiện ngay (Nếu muốn duyệt trước thì đổi thành 0)
        review.setCreatedAt(LocalDateTime.now());

        ProductReviewEntity saved = reviewRepository.save(review);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", saved.getId());
        res.put("customerName", saved.getCustomerName());
        res.put("avatarInitials", saved.getAvatarInitials());
        res.put("rating", saved.getRating());
        res.put("content", saved.getContent());
        res.put("createdAt", saved.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));

        return ResponseEntity.ok(res);
    }
}
