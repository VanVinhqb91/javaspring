package vpasound.com.core.api;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.QuoteRequestEntity;
import vpasound.com.core.repository.QuoteRequestRepository;

@RestController
@RequestMapping("/api/public/quotes")
@RequiredArgsConstructor
public class QuotePublicRestController {

	@Value("${telegram.bot_token:}")
    private String botToken;

    @Value("${telegram.chat_id:}")
    private String chatId;
    
    private final QuoteRequestRepository quoteRepository;

    @PostMapping("/submit")
    public ResponseEntity<?> submitQuote(@RequestBody Map<String, String> payload) {
        try {
            String fullName = payload.getOrDefault("fullName", "").trim();
            String phone = payload.getOrDefault("phone", "").trim();
            String consultType = payload.getOrDefault("consultType", "").trim();
            String note = payload.getOrDefault("note", "").trim();

            if (fullName.isEmpty() || phone.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Vui lòng nhập đầy đủ Họ tên và Số điện thoại!"));
            }

            QuoteRequestEntity entity = new QuoteRequestEntity();
            entity.setFullName(fullName);
            entity.setPhone(phone);
            entity.setConsultType(consultType.isEmpty() ? "Tư vấn cấu hình âm thanh" : consultType);
            entity.setNote(note);
            entity.setStatus("NEW");
            entity.setCreatedAt(LocalDateTime.now());

            QuoteRequestEntity saved = quoteRepository.save(entity);
            sendTelegramAlert(saved);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Đã gửi yêu cầu thành công! Kỹ thuật viên VPA Sound sẽ gọi lại ngay."
            ));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", e.getMessage()));
        }
    }
    
    private void sendTelegramAlert(QuoteRequestEntity q) {
        if (botToken == null || botToken.isBlank() || chatId == null || chatId.isBlank()) return;
        try {
            String text = "🔔 YÊU CẦU BÁO GIÁ MỚI (#" + q.getId() + ")\n"
                    + "👤 Khách hàng: " + q.getFullName() + "\n"
                    + "📞 SĐT / Zalo: " + q.getPhone() + "\n"
                    + "🎛 Nhu cầu: " + q.getConsultType() + "\n"
                    + "📝 Ghi chú: " + (q.getNote() != null && !q.getNote().isEmpty() ? q.getNote() : "Không có");

            String url = "https://telegram.org" + botToken + "/sendMessage?chat_id=" + chatId
                    + "&text=" + URLEncoder.encode(text, StandardCharsets.UTF_8);

            HttpClient.newHttpClient().sendAsync(
                    HttpRequest.newBuilder().uri(URI.create(url)).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
        } catch (Exception ignored) {
        }
    }
}
