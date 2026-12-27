package vpasound.com.backend.marketings.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.temporal.ChronoUnit;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import vpasound.com.core.config.RabbitMqFacebookConfig;
import vpasound.com.core.repository.FbPostQueueRepository;
import vpasound.com.core.repository.FbVideoQueueRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class FacebookRabbitConsumer {

    private final FbPostQueueRepository queueRepository;
    private final FacebookPublishService fbPublishService;
    private final FbVideoQueueRepository videoQueueRepository;
    private final FacebookVideoPublishService videoPublishService;

    @RabbitListener(queues = RabbitMqFacebookConfig.FB_PUBLISH_QUEUE)
    public void onDelayedMessageExpired(String payload) {
        try {
            String[] parts = payload.split("\\|");
            Long queueId = Long.parseLong(parts[0]);
            String expectedScheduledAt = parts[1];

            queueRepository.findById(queueId).ifPresent(item -> {
                // Chỉ đăng nếu bài chưa bị xóa, đang PENDING và giờ hẹn trong DB khớp đúng lịch hẹn của tin nhắn này
                if ("PENDING".equals(item.getStatus())
                        && item.getScheduledAt() != null
                        && item.getScheduledAt().toString().equals(expectedScheduledAt)) {
                    fbPublishService.publishSingleQueueItem(item);
                }
            });
        } catch (Exception e) {
            System.err.println("❌ [RABBIT-FB-CONSUMER] Lỗi xử lý tin nhắn: " + e.getMessage());
        }
    }
    
    @RabbitListener(queues = RabbitMqFacebookConfig.FB_VIDEO_QUEUE)
    public void onVideoScheduledMessage(String payload) {
        try {
            String[] parts = payload.split("\\|");
            if (parts.length < 2) {
                log.warn("⚠️ [FB-VIDEO-CONSUMER] Payload không hợp lệ: {}", payload);
                return;
            }

            Long id = Long.parseLong(parts[0].trim());
            String expectedTime = parts[1].trim();

            videoQueueRepository.findById(id).ifPresentOrElse(item -> {
                if (!"PENDING".equals(item.getStatus()) || item.getScheduledAt() == null) {
                    log.info("⏭️ [FB-VIDEO-CONSUMER] Bỏ qua video ID #{} vì trạng thái hiện tại là {}", id, item.getStatus());
                    return;
                }

                // Cắt về đơn vị phút/giây để tránh lệch định dạng mili-giây (.000) khi MySQL trả về
                String dbTime = item.getScheduledAt().truncatedTo(ChronoUnit.MINUTES).toString();
                String msgTime = expectedTime.length() >= 16 ? expectedTime.substring(0, 16) : expectedTime;

                if (dbTime.equals(msgTime)) {
                    log.info("🚀 [FB-VIDEO-CONSUMER] Đến giờ đăng video ID #{}, bắt đầu đẩy lên Fanpage...", id);
                    videoPublishService.publishSingleVideo(item);
                } else {
                    log.info("⏭️ [FB-VIDEO-CONSUMER] Bỏ qua lịch cũ của video ID #{} (Lịch cũ: {}, Lịch mới: {})", id, msgTime, dbTime);
                }
            }, () -> log.info("⏭️ [FB-VIDEO-CONSUMER] Video ID #{} đã bị xóa khỏi database, bỏ qua.", id));

        } catch (Exception e) {
            log.error("❌ [FB-VIDEO-CONSUMER] Lỗi xử lý message {}: {}", payload, e.getMessage());
        }
    }
}
