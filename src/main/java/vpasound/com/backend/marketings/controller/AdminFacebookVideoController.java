package vpasound.com.backend.marketings.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vpasound.com.backend.marketings.service.FacebookRabbitProducer;
import vpasound.com.backend.marketings.service.FacebookVideoPublishService;
import vpasound.com.backend.marketings.service.GoogleDriveService;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.FbVideoQueueEntity;
import vpasound.com.core.repository.FbVideoQueueRepository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/backend/marketings/facebook-videos")
@RequiredArgsConstructor
public class AdminFacebookVideoController {

    private final FbVideoQueueRepository videoQueueRepository;
    private final FacebookRabbitProducer rabbitProducer;
    private final FacebookVideoPublishService videoPublishService;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;
    private final GoogleDriveService googleDriveService;

    @Value("${facebook.page.id}")
    private String pageId;

    @GetMapping
    public String showVideoPage(Model model) {
    	model.addAttribute("pageId", pageId);
        model.addAttribute("driveVideos", googleDriveService.listVideosInFolder()); // Danh sách video từ Drive
        model.addAttribute("pendingVideos", videoQueueRepository.findByStatusOrderByScheduledAtAsc("PENDING"));
        model.addAttribute("historyVideos", videoQueueRepository.findByStatusInOrderByPostedAtDesc(List.of("POSTED", "FAILED")));
        model.addAttribute("pageId", pageId);
        return "backend/marketings/facebook/videos";
    }

    // Xử lý lên lịch hàng loạt từ các video được tích chọn trên danh sách Google Drive
    @PostMapping("/schedule-selected")
    public String scheduleSelectedDriveVideos(
            @RequestParam(value = "selectedFileIds", required = false) List<String> selectedFileIds,
            @RequestParam("description") String description,
            @RequestParam("startAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startAt,
            @RequestParam(value = "intervalHours", defaultValue = "4") int intervalHours,
            RedirectAttributes redirectAttributes
    ) {
        if (selectedFileIds == null || selectedFileIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng tích chọn ít nhất 1 video từ Google Drive!");
            return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
        }

        // Lấy map fileId -> cleanTitle từ GoogleDriveService để giữ nguyên tên có dấu phẩy
        Map<String, String> titleMap = googleDriveService.listVideosInFolder().stream()
                .collect(java.util.stream.Collectors.toMap(
                        GoogleDriveService.DriveVideoItem::getFileId,
                        GoogleDriveService.DriveVideoItem::getCleanTitle,
                        (a, b) -> a
                ));

        int count = 0;
        for (String fileId : selectedFileIds) {
            String cleanId = fileId.trim();
            String title = titleMap.getOrDefault(cleanId, "Video Sản Phẩm VPA Sound");

            FbVideoQueueEntity item = new FbVideoQueueEntity();
            // Ghép đúng định dạng URL chuẩn của Google Drive
            item.setDriveUrl("https://drive.google.com/file/d/" + cleanId + "/view");
            item.setVideoTitle(title);
            item.setDescription(description);
            item.setScheduledAt(startAt.plusHours((long) count * intervalHours));
            item.setStatus("PENDING");

            FbVideoQueueEntity saved = videoQueueRepository.save(item);
            rabbitProducer.scheduleVideo(saved);
            count++;
        }

        redirectAttributes.addFlashAttribute("successMessage", "Đã đưa " + count + " video từ Google Drive vào hàng đợi RabbitMQ!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
    }


    @PostMapping("/schedule")
    public String scheduleDriveVideos(
            @RequestParam("driveLinks") String driveLinks,
            @RequestParam("videoTitle") String videoTitle,
            @RequestParam("description") String description,
            @RequestParam("startAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startAt,
            @RequestParam(value = "intervalHours", defaultValue = "4") int intervalHours,
            RedirectAttributes redirectAttributes
    ) {
        String[] lines = driveLinks.split("\\r?\\n");
        int count = 0;

        for (String line : lines) {
            String url = line.trim();
            if (url.isEmpty()) continue;

            FbVideoQueueEntity item = new FbVideoQueueEntity();
            item.setDriveUrl(url);
            item.setVideoTitle(lines.length > 1 ? videoTitle + " #" + (count + 1) : videoTitle);
            item.setDescription(description);
            item.setScheduledAt(startAt.plusHours((long) count * intervalHours));
            item.setStatus("PENDING");

            FbVideoQueueEntity saved = videoQueueRepository.save(item);
            rabbitProducer.scheduleVideo(saved);
            count++;
        }

        redirectAttributes.addFlashAttribute("successMessage", "Đã lên lịch " + count + " video Google Drive vào RabbitMQ!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
    }

    @PostMapping("/update/{id}")
    public String updateVideo(
            @PathVariable Long id,
            @RequestParam("driveUrl") String driveUrl,
            @RequestParam("videoTitle") String videoTitle,
            @RequestParam("description") String description,
            @RequestParam("scheduledAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime scheduledAt,
            RedirectAttributes redirectAttributes
    ) {
        videoQueueRepository.findById(id).ifPresent(item -> {
            item.setDriveUrl(driveUrl.trim());
            item.setVideoTitle(videoTitle);
            item.setDescription(description);
            item.setScheduledAt(scheduledAt);
            rabbitProducer.scheduleVideo(videoQueueRepository.save(item));
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật lịch đăng video #" + id);
        });
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
    }

    @PostMapping("/publish-now/{id}")
    public String publishNow(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        videoQueueRepository.findById(id).ifPresent(videoPublishService::publishSingleVideo);
        redirectAttributes.addFlashAttribute("successMessage", "Đã gửi lệnh đăng video lên Fanpage!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
    }

    @PostMapping("/delete/{id}")
    public String deleteVideo(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        videoQueueRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa video khỏi hàng đợi!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
    }
    
    @GetMapping("/delete-history/{id}")
    public String deleteHistoryVideo(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    	if (videoQueueRepository.deleteHistoryItemById(id) == 0) {
            throw new IllegalStateException(
                "Không xoá được: id không tồn tại hoặc status không phải POSTED/FAIL");
        }
    	int resultId = videoQueueRepository.deleteHistoryItemById(id);
    	
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa video History khỏi History Post Videos ID: " + resultId);
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
    }
    
    @GetMapping("/re-upload/{id}")
    public String reuploadVideo(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        videoQueueRepository.findById(id).ifPresent(oldItem -> {
            FbVideoQueueEntity cloneItem = new FbVideoQueueEntity();
            cloneItem.setDriveUrl(oldItem.getDriveUrl());
            cloneItem.setVideoTitle(oldItem.getVideoTitle());
            cloneItem.setDescription(oldItem.getDescription());
            cloneItem.setScheduledAt(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusHours(1));
            cloneItem.setStatus("PENDING");

            FbVideoQueueEntity saved = videoQueueRepository.save(cloneItem);
            rabbitProducer.scheduleVideo(saved);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã đưa video \"" + oldItem.getVideoTitle() + "\" trở lại hàng đợi (mặc định chạy sau 1 giờ, bạn có thể sửa lại giờ ở trên)!");
        });
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/facebook-videos");
    }
}
