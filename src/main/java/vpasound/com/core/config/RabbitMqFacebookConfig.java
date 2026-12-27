package vpasound.com.core.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMqFacebookConfig {

    public static final String FB_DELAYED_EXCHANGE = "fb.post.delayed.exchange";
    public static final String FB_PUBLISH_QUEUE = "fb.post.publish.queue";
    public static final String FB_ROUTING_KEY = "fb.post.routing.key";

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
}
