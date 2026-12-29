package vpasound.com.backend.marketings.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import vpasound.com.core.entity.FbVideoQueueEntity;
import vpasound.com.core.repository.FbVideoQueueRepository;
import vpasound.com.fontend.home.service.TelegramSmsService;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class FacebookVideoPublishService {

    private final FbVideoQueueRepository videoQueueRepository;
    private final FacebookRabbitProducer facebookRabbitProducer;
    private final TelegramSmsService telegramSmsService;
    private final RestTemplate restTemplate = new RestTemplate();
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Value("${facebook.page.id}")
    private String pageId;

    @Value("${facebook.page.access-token}")
    private String pageAccessToken;
    
    @Value("${facebook.graph.api-url}")
    private String graphUrl;

    @Value("${google.drive.api-key:}")
    private String googleDriveApiKey;

    public void publishSingleVideo(FbVideoQueueEntity item) {
        try {
            String directVideoUrl = convertToDirectDriveUrl(item.getDriveUrl());
            // Bắt buộc dùng subdomain facebook.com cho đăng video
            String videoEndpoint = "https://graph.facebook.com/v26.0/" + pageId + "/videos";

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("access_token", pageAccessToken);
            body.add("file_url", directVideoUrl);

            if (item.getVideoTitle() != null && !item.getVideoTitle().isBlank()) {
                body.add("title", item.getVideoTitle());
            }
            if (item.getDescription() != null && !item.getDescription().isBlank()) {
                body.add("description", item.getDescription());
            }

            log.info("⏳ [FB-DRIVE-VIDEO] Đang gửi video từ Google Drive lên Facebook: {}", directVideoUrl);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(videoEndpoint, body, Map.class);

            String fbVideoId = extractIdOnly(response);

            item.setStatus("POSTED");
            item.setFbVideoId(fbVideoId);
            item.setPostedAt(LocalDateTime.now(VN_ZONE));
            item.setErrorMessage(null);
            log.info("✅ [FB-DRIVE-VIDEO] Đăng thành công ID #{} -> FB Video ID: {}", item.getId(), fbVideoId);
            
            // Thông báo qua Telegram Bot khi có bài đăng thành công mới
            CompletableFuture.runAsync(() -> {
            	telegramSmsService.sendNotificationSms("Đăng Video Facebook", "Đăng Video Auto từ Rabbit Mq thông qua vpasound.com", fbVideoId);
            });
            
            String videoComment = "👉 Xem chi tiết thông số kỹ thuật & đặt hàng online tại:\n"
                    + "🔗 https://vpasound.com"
                    + "📞 Hotline / Zalo tư vấn lắp đặt tận nơi: 0901.139.401 gặp Vinh";

            facebookRabbitProducer.scheduleDelayedComment(pageId + "_" + fbVideoId, videoComment, 10);

        } catch (Exception e) {
            item.setStatus("FAILED");
            item.setErrorMessage(e.getMessage());
            log.error("❌ [FB-DRIVE-VIDEO] Lỗi đăng video ID #{}: {}", item.getId(), e.getMessage());
        }

        videoQueueRepository.save(item);
    }

    private String convertToDirectDriveUrl(String driveUrl) {
        if (driveUrl == null || driveUrl.isBlank()) {
            throw new IllegalArgumentException("Link Google Drive không được để trống.");
        }
        Pattern pattern = Pattern.compile("(?:/d/|id=)([a-zA-Z0-9_-]{25,})");
        Matcher matcher = pattern.matcher(driveUrl.trim());
        if (matcher.find()) {
        	String fileId = matcher.group(1);
        	if (googleDriveApiKey != null && !googleDriveApiKey.isBlank()) {
        	    return "https://www.googleapis.com/drive/v3/files/" + fileId
        	            + "?alt=media&key=" + googleDriveApiKey.trim();
        	}
        	return "https://drive.google.com/uc?export=download&id=" + fileId;
        }
        return driveUrl.trim();
    }

    // Chỉ lấy riêng Video ID, bỏ phần Page ID phía trước nếu có
    private String extractIdOnly(Map<String, Object> res) {
        if (res == null || res.get("id") == null) {
            return "VIDEO_POSTED";
        }
        String rawId = res.get("id").toString();
        return rawId.contains("_") ? rawId.substring(rawId.indexOf("_") + 1) : rawId;
    }
}
