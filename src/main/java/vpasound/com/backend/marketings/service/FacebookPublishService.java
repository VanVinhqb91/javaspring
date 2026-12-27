package vpasound.com.backend.marketings.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import vpasound.com.core.entity.FbPostQueueEntity;
import vpasound.com.core.repository.FbPostQueueRepository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FacebookPublishService {

    private final FbPostQueueRepository queueRepository;
    private final RestTemplate restTemplate;

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Value("${facebook.page.id}")
    private String pageId;

    @Value("${facebook.page.access-token}")
    private String pageAccessToken;

    @Value("${app.domain:https://vpasound.com}")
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
        } catch (Exception e) {
            item.setStatus("FAILED");
            item.setErrorMessage(e.getMessage());
            System.err.println("❌ [FB-AUTO-POST] Lỗi đăng bài ID #" + item.getId() + ": " + e.getMessage());
        }
        queueRepository.save(item);
    }
}
