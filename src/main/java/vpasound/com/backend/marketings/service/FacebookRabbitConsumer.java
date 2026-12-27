package vpasound.com.backend.marketings.service;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import vpasound.com.core.config.RabbitMqFacebookConfig;
import vpasound.com.core.repository.FbPostQueueRepository;

@Service
@RequiredArgsConstructor
public class FacebookRabbitConsumer {

    private final FbPostQueueRepository queueRepository;
    private final FacebookPublishService fbPublishService;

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
}
