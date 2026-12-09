package vpasound.com.core.api;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.QuoteRequestEntity;
import vpasound.com.core.repository.QuoteRequestRepository;
import vpasound.com.fontend.home.service.TelegramSmsService;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/public/quotes")
@RequiredArgsConstructor
public class QuotePublicRestController {

    private final QuoteRequestRepository quoteRepository;
    private final TelegramSmsService telegramSmsService;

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
            
            // Bắn thông báo Telegram chạy ngầm chứa cả tên khách và nội dung chat
            CompletableFuture.runAsync(() -> {
            	telegramSmsService.sendNotificationSms("Yêu cầu tư vấn", saved.getFullName(), saved.getNote());
            });

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Đã gửi yêu cầu thành công! Kỹ thuật viên VPA Sound sẽ gọi lại ngay."
            ));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", e.getMessage()));
        }
    }
}
