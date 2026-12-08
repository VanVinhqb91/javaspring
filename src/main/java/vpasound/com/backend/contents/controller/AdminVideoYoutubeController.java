package vpasound.com.backend.contents.controller;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.VideoYoutubeEntity;
import vpasound.com.core.repository.VideoYoutubeRepository;

@Controller
@RequestMapping("/backend/contents/videos")
@RequiredArgsConstructor
public class AdminVideoYoutubeController {

    private final VideoYoutubeRepository videoRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    @GetMapping("")
    public String listVideos(Model model) {
        model.addAttribute("videos", videoRepository.findAllByOrderByOrderByAscIdDesc());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/contents/videos/list";
    }

    @PostMapping("/save")
    public String saveVideo(
            @RequestParam(required = false) Long id,
            @RequestParam String title,
            @RequestParam String youtubeUrlOrId,
            @RequestParam(defaultValue = "10:00") String duration,
            @RequestParam(defaultValue = "0") Integer orderBy,
            @RequestParam(defaultValue = "1") Integer status,
            RedirectAttributes redirectAttributes
    ) {
        try {
            String extractedId = extractYoutubeId(youtubeUrlOrId);
            if (extractedId == null || extractedId.isBlank()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Link hoặc mã YouTube ID không hợp lệ!");
                return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/videos");
            }

            VideoYoutubeEntity entity = (id != null)
                    ? videoRepository.findById(id).orElse(new VideoYoutubeEntity())
                    : new VideoYoutubeEntity();

            entity.setTitle(title.trim());
            entity.setYoutubeId(extractedId);
            entity.setDuration(duration != null && !duration.isBlank() ? duration.trim() : "5:20");
            entity.setOrderBy(orderBy != null ? orderBy : 0);
            entity.setStatus(status != null ? status : 1);

            videoRepository.save(entity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu video YouTube thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi lưu video: " + e.getMessage());
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/videos");
    }

    @PostMapping("/delete/{id}")
    public String deleteVideo(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        videoRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa video!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/videos");
    }

    // Tự động tách YouTube ID từ mọi định dạng link (watch?v=, youtu.be/, embed/, shorts/)
    private String extractYoutubeId(String input) {
        if (input == null) return null;
        String trimmed = input.trim();
        if (trimmed.matches("^[a-zA-Z0-9_-]{11}$")) {
            return trimmed;
        }
        Pattern pattern = Pattern.compile("(?:v=|youtu\\.be/|embed/|shorts/)([a-zA-Z0-9_-]{11})");
        Matcher matcher = pattern.matcher(trimmed);
        return matcher.find() ? matcher.group(1) : trimmed;
    }
}