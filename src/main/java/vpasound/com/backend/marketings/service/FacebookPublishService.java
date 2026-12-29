package vpasound.com.backend.marketings.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import vpasound.com.core.entity.FbPostQueueEntity;
import vpasound.com.core.repository.FbPostQueueRepository;
import vpasound.com.fontend.home.service.TelegramSmsService;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class FacebookPublishService {

    private final FbPostQueueRepository queueRepository;
    private final RestTemplate restTemplate;
    private final FacebookRabbitProducer facebookRabbitProducer;
    private final TelegramSmsService telegramSmsService;

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Value("${facebook.page.id}")
    private String pageId;

    @Value("${facebook.page.access-token}")
    private String pageAccessToken;
    
    @Value("${facebook.graph.api-url}")
    private String graphUrl;

    @Value("${app.domain:http://vpasound.com}")
    private String appDomain;

    public void publishSingleQueueItem(FbPostQueueEntity item) {
        try {
            String fullImageUrl = item.getImageUrl();
            if (fullImageUrl != null && !fullImageUrl.startsWith("http")) {
                fullImageUrl = appDomain + (fullImageUrl.startsWith("/") ? "" : "/") + fullImageUrl;
            }

            Map<String, Object> body = new HashMap<>();
            body.put("access_token", pageAccessToken);

            String endpoint;
            if (fullImageUrl != null && fullImageUrl.startsWith("http")) {
                endpoint = "https://graph.facebook.com/" + pageId + "/photos";
                body.put("url", fullImageUrl);
                body.put("caption", item.getCustomCaption());
            } else {
                endpoint = "https://graph.facebook.com/" + pageId + "/feed";
                body.put("message", item.getCustomCaption());
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> res = restTemplate.postForObject(endpoint, body, Map.class);
            String postId = (res != null && res.get("id") != null) ? res.get("id").toString() : "OK";
            String fbPostId = postId.substring(postId.indexOf('_') + 1);
            item.setStatus("POSTED");
            item.setFbPostId(fbPostId);
            item.setPostedAt(LocalDateTime.now(VN_ZONE));
            item.setErrorMessage(null);
            System.out.println("✅ [FB-AUTO-POST] Đăng thành công bài ID #" + item.getId() + " -> FB ID: " + fbPostId);
            
            // Thông báo qua Telegram Bot khi có bài đăng thành công mới
            CompletableFuture.runAsync(() -> {
            	telegramSmsService.sendNotificationSms(
            			"Đăng bài Facebook", 
            			"Bài đăng Auto từ Rabbit Mq thông qua vpasound.com", 
            			"ID: " +fbPostId
            			);
            });
            
            // Gọi ngay sau khi đăng bài thành công và đã tách được postId:
            String productUrl = appDomain + "/san-pham/" + item.getProduct().getSlug() + "-sid" + item.getProductId() + ".html";
            String commentText = "👉 Xem chi tiết thông số kỹ thuật & đặt hàng online tại:\n"
                    + "🔗 " + productUrl + "\n"
                    + "📞 Hotline / Zalo tư vấn lắp đặt tận nơi: 0901.139.401 gặp Vinh";

            facebookRabbitProducer.scheduleDelayedComment(postId, commentText, 1);
            
        } catch (Exception e) {
            item.setStatus("FAILED");
            item.setErrorMessage(e.getMessage());
            System.err.println("❌ [FB-AUTO-POST] Lỗi đăng bài ID #" + item.getId() + ": " + e.getMessage());
        }
        queueRepository.save(item);
    }
}
