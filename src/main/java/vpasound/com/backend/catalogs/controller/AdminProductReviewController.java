package vpasound.com.backend.catalogs.controller;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.ProductReviewEntity;
import vpasound.com.core.repository.ProductReviewRepository;

@Controller
@RequiredArgsConstructor
public class AdminProductReviewController {

    private final ProductReviewRepository reviewRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách bình luận & đánh giá (Giao diện bảng m2-grid-table)
    @GetMapping("/backend/catalogs/reviews")
    public String listReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            Model model
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ProductReviewEntity> reviewPage = reviewRepository.findAllByParentIdIsNullOrderByCreatedAtDesc(pageable);

        model.addAttribute("reviewPage", reviewPage);
        model.addAttribute("reviews", reviewPage.getContent());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/catalogs/product/review";
    }

    // 2. Trang chi tiết bình luận & trả lời (Review Detail)
    @GetMapping("/backend/catalogs/reviews/detail/{id}")
    public String viewReviewDetail(@PathVariable Long id, Model model) {
        ProductReviewEntity review = reviewRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đánh giá ID: " + id));

        model.addAttribute("review", review);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/catalogs/product/review_detail";
    }

    // 3. Kỹ thuật viên VPA Sound trả lời bình luận
    @PostMapping("/backend/catalogs/reviews/reply")
    public String replyReview(
            @RequestParam Long parentId,
            @RequestParam Long productId,
            @RequestParam String replyContent,
            RedirectAttributes redirectAttributes
    ) {
        if (replyContent != null && !replyContent.isBlank()) {
            ProductReviewEntity reply = new ProductReviewEntity();
            reply.setProductId(productId);
            reply.setParentId(parentId);
            reply.setCustomerName("Kỹ Thuật VPA Sound");
            reply.setContent(replyContent.trim());
            reply.setIsAdminReply(true);
            reply.setIsVerifiedBuyer(false);
            reply.setStatus(1);
            reply.setCreatedAt(LocalDateTime.now());
            reviewRepository.save(reply);

            redirectAttributes.addFlashAttribute("successMessage", "Đã gửi phản hồi kỹ thuật thành công!");
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/reviews/detail/" + parentId);
    }

    // 4. Bật / Tắt nhãn "Đã mua tại VPA Sound"
    @PostMapping("/backend/catalogs/reviews/toggle-verified/{id}")
    public String toggleVerified(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        reviewRepository.findById(id).ifPresent(rev -> {
            rev.setIsVerifiedBuyer(!Boolean.TRUE.equals(rev.getIsVerifiedBuyer()));
            reviewRepository.save(rev);
        });
        redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái xác minh mua hàng!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/reviews/detail/" + id);
    }

    // 5. Ẩn / Hiện bình luận
    @PostMapping("/backend/catalogs/reviews/toggle-status/{id}")
    public String toggleStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        reviewRepository.findById(id).ifPresent(rev -> {
            rev.setStatus(rev.getStatus() != null && rev.getStatus() == 1 ? 0 : 1);
            reviewRepository.save(rev);
        });
        redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái hiển thị!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/reviews/detail/" + id);
    }

    // 6. Xóa bình luận gốc hoặc xóa câu trả lời con
    @PostMapping("/backend/catalogs/reviews/delete/{id}")
    public String deleteReview(
            @PathVariable Long id,
            @RequestParam(required = false) Long parentId,
            RedirectAttributes redirectAttributes
    ) {
        reviewRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa nội dung!");
        if (parentId != null) {
            return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/reviews/detail/" + parentId);
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/reviews");
    }
}
