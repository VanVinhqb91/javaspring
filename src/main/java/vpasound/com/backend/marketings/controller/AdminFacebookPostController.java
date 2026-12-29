package vpasound.com.backend.marketings.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vpasound.com.backend.marketings.service.FacebookPublishService;
import vpasound.com.backend.marketings.service.FacebookRabbitProducer;
import vpasound.com.core.entity.FbPostQueueEntity;
import vpasound.com.core.entity.FbVideoQueueEntity;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.FbPostQueueRepository;
import vpasound.com.core.repository.ProductRepository;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Value;

import vpasound.com.core.config.RabbitMqFacebookConfig;
import vpasound.com.core.config.SecretUrlKeyAdmin;

@Controller
@RequestMapping("/backend/marketings/facebook-posts")
@RequiredArgsConstructor
public class AdminFacebookPostController {

	@Value("${facebook.page.id}")
    private String pageId;
	
	private final FbPostQueueRepository queueRepository;
    private final ProductRepository productRepository;
    private final FacebookRabbitProducer rabbitProducer;
    private final FacebookPublishService fbPublishService;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;
    private final AmqpAdmin amqpAdmin;

    @GetMapping
    public String showFacebookManager(Model model) {
        model.addAttribute("products", productRepository.findAll());
        model.addAttribute("usedProductIds", queueRepository.findAllQueuedOrPostedProductIds());
        model.addAttribute("pendingQueue", queueRepository.findByStatusOrderByScheduledAtAsc("PENDING"));
        model.addAttribute("postHistory", queueRepository.findTop50ByStatusInOrderByPostedAtDescIdDesc(List.of("POSTED", "FAILED")));
        model.addAttribute("pageId", pageId);
        return "backend/marketings/facebook/index";
    }

    // Lên lịch tự động nhiều ngày liên tiếp (VD: Chọn 10 sản phẩm -> 10 ngày liên tiếp)
    @PostMapping("/add")
    public String addProductsToQueue(
            @RequestParam(value = "productIds", required = false) List<Long> productIds,
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("postTime") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime postTime,
            @RequestParam(value = "postsPerDay", defaultValue = "1") int postsPerDay,
            @RequestParam(value = "ignoreDuplicate", defaultValue = "false") boolean ignoreDuplicate,
            RedirectAttributes redirectAttributes
    ) {
        if (productIds == null || productIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng tích chọn ít nhất 1 sản phẩm!");
            return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
        }

        Set<Long> usedIds = queueRepository.findAllQueuedOrPostedProductIds();
        int addedCount = 0;

        for (Long pid : productIds) {
            if (!ignoreDuplicate && usedIds.contains(pid)) {
                continue;
            }

            ProductEntity product = productRepository.findById(pid).orElse(null);
            if (product != null) {
                int dayOffset = addedCount / Math.max(1, postsPerDay);
                int slotInDay = addedCount % Math.max(1, postsPerDay);

                LocalDate targetDate = startDate.plusDays(dayOffset);
                LocalTime targetTime = postTime.plusHours(slotInDay * 5L);

                FbPostQueueEntity item = new FbPostQueueEntity();
                item.setProductId(product.getId());
                item.setImageUrl(product.getUrlImage());
                item.setScheduledAt(LocalDateTime.of(targetDate, targetTime));
                item.setStatus("PENDING");
                item.setCustomCaption(buildDefaultCaption(product));

                FbPostQueueEntity saved = queueRepository.save(item);
                // Đẩy hẹn giờ sang RabbitMQ
                rabbitProducer.schedulePost(saved);
                addedCount++;
            }
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Đã lên lịch tự động cho " + addedCount + " sản phẩm từ ngày " + startDate + "!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
    }

    // Cập nhật giờ hẹn riêng & nội dung bài viết
    @PostMapping("/update/{id}")
    public String updateQueueItem(
            @PathVariable Long id,
            @RequestParam("scheduledAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime scheduledAt,
            @RequestParam("customCaption") String customCaption,
            RedirectAttributes redirectAttributes
    ) {
        queueRepository.findById(id).ifPresent(item -> {
            item.setScheduledAt(scheduledAt);
            item.setCustomCaption(customCaption);
            FbPostQueueEntity saved = queueRepository.save(item);
            // Đẩy lịch mới sang RabbitMQ (tin nhắn cũ tự động bị vô hiệu hóa nhờ đối chiếu scheduledAt)
            rabbitProducer.schedulePost(saved);
        });
        redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật lịch đăng riêng cho bài viết!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
    }

    // Đăng ngay lập tức
    @PostMapping("/publish-now/{id}")
    public String publishNow(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        queueRepository.findById(id).ifPresent(fbPublishService::publishSingleQueueItem);
        redirectAttributes.addFlashAttribute("successMessage", "Đã thực thi lệnh đăng ngay lên Fanpage Facebook!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
    }

    // Xóa khỏi hàng đợi (Consumer sẽ tự bỏ qua khi tin nhắn hết hạn)
    @PostMapping("/delete/{id}")
    public String deleteQueueItem(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        queueRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa thành công Hàng Đợi Bài Post có ID: " + id);
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
    }
    
    // Xoa Post History
    @GetMapping("/delete-history/{id}")
    public String deleteHistoryItem(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    	if (queueRepository.deleteHistoryItemById(id) == 0) {
            throw new IllegalStateException(
                "Không xoá được: id không tồn tại hoặc status không phải POSTED/FAIL");
        }
    	int resultId = queueRepository.deleteHistoryItemById(id);
    	redirectAttributes.addFlashAttribute("successMessage", "Đã xóa thành công bài Post có ID: " + resultId);
    	return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
    }
    
    // Thêm vào danh sách field @RequiredArgsConstructor
    @PostMapping("/clear-all-pending")
    public String clearAllPendingAndPurgeRabbit(RedirectAttributes redirectAttributes) {
        // 1. Xóa toàn bộ bài đang chờ (PENDING) trong MySQL
        List<FbPostQueueEntity> pendingList = queueRepository.findByStatusOrderByScheduledAtAsc("PENDING");
        queueRepository.deleteAll(pendingList);

        // 2. Xóa & tạo lại Delayed Exchange trên RabbitMQ để dọn sạch toàn bộ tin nhắn đang đếm ngược
        //amqpAdmin.deleteExchange(RabbitMqFacebookConfig.FB_DELAYED_EXCHANGE);
        //amqpAdmin.initialize();
        // 2. Xóa bảng đếm ngược của plugin delayed_message trên container RabbitMQ
        try {
            new ProcessBuilder("docker", "exec", "rabbitmq-vpa", "rabbitmqctl", "eval", "mnesia:clear_table(rabbit_delayed_message).")
                    .start()
                    .waitFor();
        } catch (Exception ignored) {
            // Nếu web chạy khác container/máy chủ không gọi được lệnh docker thì Consumer vẫn tự hủy tin nhắn khi đến hạn
        }

        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa toàn bộ hàng đợi và dọn sạch tin nhắn trên RabbitMQ!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
    }

    @GetMapping("/re-upload/{id}")
    public String repostItem(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    	queueRepository.findById(id).ifPresent(oldItem -> {
            FbPostQueueEntity cloneItem = new FbPostQueueEntity();
            // Gắn lại đối tượng ProductEntity từ bài cũ
            cloneItem.setProductId(oldItem.getProductId());
            cloneItem.setImageUrl(oldItem.getImageUrl());
            cloneItem.setCustomCaption(oldItem.getCustomCaption());
            cloneItem.setScheduledAt(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusHours(1));
            cloneItem.setStatus("PENDING");

            FbPostQueueEntity saved = queueRepository.save(cloneItem);
            rabbitProducer.schedulePost(saved);

            String displayName = (oldItem.getProduct() != null) ? oldItem.getProduct().getName() : "Bài viết #" + id;
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã đưa bài \"" + displayName + "\" quay lại hàng đợi (mặc định chạy sau 1 giờ, bạn có thể chỉnh lại giờ ở trên)!");
        });
    	return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-posts");
    }

    private String buildDefaultCaption(ProductEntity p) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
//        String priceText = (p.getPrice() != null && p.getPrice() > 0)
//                ? new DecimalFormat("#,###", symbols).format(p.getPrice()) + " ₫"
//                : "Liên hệ nhận báo giá tốt nhất";

        String slug = (p.getSlug() != null && !p.getSlug().isBlank()) ? p.getSlug().trim() : "";
        if (!slug.isEmpty() && !slug.startsWith("/")) {
            slug = "/san-pham/" + slug + "-sid" + p.getId() + ".html";
        }

        return "🔥 " + p.getName().toUpperCase() + "\n\n"
                + "✅ Hàng chính hãng - Bảo hành dài hạn - Giao hàng toàn quốc\n"
                + "👉 Liên hệ nhận báo giá tốt nhất\n"
                + "👉 Xem thông số chi tiết & đặt hàng tại: http://vpasound.com"+slug+"\n"
                + "📞 Hotline / Zalo tư vấn: 0901.139.401 gặp Vinh\n"
                + "#VPASound #AmThanhChuyenNghiep #DanKaraoke #Audio";
    }
}
