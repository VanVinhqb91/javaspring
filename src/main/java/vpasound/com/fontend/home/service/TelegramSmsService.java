package vpasound.com.fontend.home.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class TelegramSmsService {
	@Value("${telegram.bot_token}")
    private String botToken;

    @Value("${telegram.chat_id}")
    private String chatId;

    private final RestTemplate restTemplate = new RestTemplate();

    public void sendNotificationSms(String topic, String guestName, String content) {
        try {
            // Nội dung thông báo hiển thị trên ứng dụng Telegram (hỗ trợ cả tiếng Việt có dấu thoải mái)
            String messageText = "🔔 <b> ["+escapeHtml(topic)+"] | ["+escapeHtml(guestName)+"]</b>\n"
            		 + "Nội dung: " + escapeHtml(content) + "\n"
            		 + "Hãy vào trang Quản trị để kiểm tra.";

            // ĐÚNG: Sửa thành api.telegram.org và thêm chữ /bot trước mã token
            String url = "https://api.telegram.org/bot" + botToken + "/sendMessage";

            java.util.Map<String, Object> body = new java.util.HashMap<>();
            body.put("chat_id", chatId);
            body.put("text", messageText);
            body.put("parse_mode", "HTML");
            
            // Kích hoạt gọi link URL ngầm để gửi thông báo đi
            restTemplate.postForObject(url, body, String.class);
            
            System.out.println(">>> Đã kích hoạt Telegram Bot gửi thông báo thành công cho Admin!");
        } catch (Exception e) {
            System.err.println("Lỗi gửi thông báo qua Telegram: " + e.getMessage());
        }
    }
    
    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;");
    }
}
