package vpasound.com.core.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMqFacebookConfig {

    public static final String FB_DELAYED_EXCHANGE = "facebook.post.delayed.exchange";
    public static final String FB_PUBLISH_QUEUE = "facebook.post.publish.queue";
    public static final String FB_ROUTING_KEY = "facebook.post.routing.key";
    public static final String FB_VIDEO_QUEUE = "facebook.video.publish.queue";
    public static final String FB_VIDEO_ROUTING_KEY = "facebook.video.routing.key";
    public static final String FB_COMMENT_QUEUE = "facebook.comment.publish.queue";
    public static final String FB_COMMENT_ROUTING_KEY = "facebook.comment.routing.key";

    @Bean
    public CustomExchange fbDelayedExchange() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-delayed-type", "direct");
        return new CustomExchange(FB_DELAYED_EXCHANGE, "x-delayed-message", true, false, args);
    }

    @Bean
    public Queue fbPublishQueue() {
        return QueueBuilder.durable(FB_PUBLISH_QUEUE).build();
    }

    @Bean
    public Binding fbPostBinding(Queue fbPublishQueue, CustomExchange fbDelayedExchange) {
        return BindingBuilder.bind(fbPublishQueue)
                .to(fbDelayedExchange)
                .with(FB_ROUTING_KEY)
                .noargs();
    }
    
    @Bean
    public Queue fbVideoQueue() {
        return QueueBuilder.durable(FB_VIDEO_QUEUE).build();
    }

    @Bean
    public Binding fbVideoBinding(Queue fbVideoQueue, CustomExchange fbDelayedExchange) {
        return BindingBuilder.bind(fbVideoQueue)
                .to(fbDelayedExchange)
                .with(FB_VIDEO_ROUTING_KEY)
                .noargs();
    }
    
    @Bean
    public Queue fbCommentQueue() {
        return QueueBuilder.durable(FB_COMMENT_QUEUE).build();
    }

    @Bean
    public Binding fbCommentBinding(Queue fbCommentQueue, CustomExchange fbDelayedExchange) {
        return BindingBuilder.bind(fbCommentQueue)
                .to(fbDelayedExchange)
                .with(FB_COMMENT_ROUTING_KEY)
                .noargs();
    }
}
