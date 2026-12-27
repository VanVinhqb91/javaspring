package vpasound.com.backend.marketings.service;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import vpasound.com.core.config.RabbitMqFacebookConfig;
import vpasound.com.core.entity.FbPostQueueEntity;
import vpasound.com.core.entity.FbVideoQueueEntity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class FacebookRabbitProducer {

    private final RabbitTemplate rabbitTemplate;
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public void schedulePost(FbPostQueueEntity item) {
        if (item.getScheduledAt() == null || !"PENDING".equals(item.getStatus())) {
            return;
        }

        long delayMillis = Duration.between(LocalDateTime.now(VN_ZONE), item.getScheduledAt()).toMillis();
        if (delayMillis < 0) {
            delayMillis = 0;
        }

        final long finalDelay = delayMillis;
        String payload = item.getId() + "|" + item.getScheduledAt().toString();

        rabbitTemplate.convertAndSend(
                RabbitMqFacebookConfig.FB_DELAYED_EXCHANGE,
                RabbitMqFacebookConfig.FB_ROUTING_KEY,
                payload,
                message -> {
                    message.getMessageProperties().setHeader("x-delay", finalDelay);
                    message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return message;
                }
        );
    }
    
    public void scheduleVideo(FbVideoQueueEntity item) {
        if (item.getScheduledAt() == null || !"PENDING".equals(item.getStatus())) {
            return;
        }

        long delayMillis = Math.max(0, Duration.between(LocalDateTime.now(VN_ZONE), item.getScheduledAt()).toMillis());
        String payload = item.getId() + "|" + item.getScheduledAt().toString();

        rabbitTemplate.convertAndSend(
                RabbitMqFacebookConfig.FB_DELAYED_EXCHANGE,
                RabbitMqFacebookConfig.FB_VIDEO_ROUTING_KEY,
                payload,
                message -> {
                    message.getMessageProperties().setHeader("x-delay", delayMillis);
                    message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return message;
                }
        );
    }

}
