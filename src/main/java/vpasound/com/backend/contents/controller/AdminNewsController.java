package vpasound.com.backend.contents.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.NewsEntity;
import vpasound.com.core.repository.NewsRepository;


@Controller
@RequestMapping("/backend/contents/news")
@RequiredArgsConstructor
public class AdminNewsController {

    private final NewsRepository newsRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    private static final String UPLOAD_NEWS_DIR = "public/uploads/news_images/";

    // 1. Danh sách bài viết
    @GetMapping("")
    public String listNews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            Model model
    ) {
        Page<NewsEntity> newsPage = newsRepository.searchNews(category, keyword, PageRequest.of(page, size));
        model.addAttribute("newsPage", newsPage);
        model.addAttribute("newsList", newsPage.getContent());
        model.addAttribute("currentCategory", category != null ? category : "");
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/contents/news/list";
    }

    // 2. Form Thêm bài viết mới
    @GetMapping("/create")
    public String showCreateForm(Model model) {
        model.addAttribute("news", new NewsEntity());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/contents/news/form";
    }

    // 3. Form Chỉnh sửa bài viết
    @GetMapping("/update/{id}")
    public String showUpdateForm(@PathVariable Long id, Model model) {
        NewsEntity news = newsRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài viết ID: " + id));
        model.addAttribute("news", news);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/contents/news/form";
    }

    // 4. Lưu bài viết (Dùng chung cho cả Thêm mới và Cập nhật)
    @PostMapping("/save")
    public String saveNews(
            @ModelAttribute("news") NewsEntity formNews,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam(name = "action", defaultValue = "saveAndClose") String action,
            RedirectAttributes redirectAttributes
    ) {
        try {
            NewsEntity entity = (formNews.getId() != null)
                    ? newsRepository.findById(formNews.getId()).orElse(new NewsEntity())
                    : new NewsEntity();

            entity.setTitle(formNews.getTitle().trim());
            entity.setCategory(formNews.getCategory());
            entity.setSummary(formNews.getSummary());
            entity.setContent(formNews.getContent());
            entity.setAuthor(formNews.getAuthor() != null && !formNews.getAuthor().isBlank() ? formNews.getAuthor().trim() : "Kỹ Thuật VPA Sound");
            entity.setIsFeatured(Boolean.TRUE.equals(formNews.getIsFeatured()));
            entity.setStatus(formNews.getStatus() != null ? formNews.getStatus() : 1);
            entity.setSeoMetaTitle(formNews.getSeoMetaTitle());
            entity.setSeoMetaDescription(formNews.getSeoMetaDescription());

            // Xử lý Slug tự động từ Tiêu đề nếu bỏ trống
            String rawSlug = (formNews.getSlug() != null && !formNews.getSlug().isBlank())
                    ? toSlug(formNews.getSlug())
                    : toSlug(formNews.getTitle());

            // Chống trùng Slug
            if (entity.getId() == null && newsRepository.existsBySlug(rawSlug)) {
                rawSlug = rawSlug + "-" + System.currentTimeMillis() % 10000;
            } else if (entity.getId() != null && newsRepository.existsBySlugAndIdNot(rawSlug, entity.getId())) {
                rawSlug = rawSlug + "-" + entity.getId();
            }
            entity.setSlug(rawSlug);

            // Upload ảnh đại diện nếu có chọn file mới
            if (imageFile != null && !imageFile.isEmpty() && imageFile.getOriginalFilename() != null) {
                Path uploadPath = Paths.get(UPLOAD_NEWS_DIR);
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                String fileName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename().replaceAll("\\s+", "-");
                Files.write(uploadPath.resolve(fileName), imageFile.getBytes());
                entity.setThumbnail("/uploads/news_images/" + fileName);
            }

            if (entity.getId() == null) {
                entity.setCreatedAt(LocalDateTime.now());
            }

            NewsEntity saved = newsRepository.save(entity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu bài viết \"" + saved.getTitle() + "\" thành công!");

            if ("saveAndContinue".equals(action)) {
                return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/news/update/" + saved.getId());
            }
            return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/news");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi lưu bài viết: " + e.getMessage());
            return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/news");
        }
    }

    // 5. Xóa bài viết
    @GetMapping("/delete/{id}")
    public String deleteNews(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        newsRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa bài viết thành công!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/news");
    }

    // Helper chuyển Tiếng Việt thành Slug chuẩn SEO
    private String toSlug(String input) {
        if (input == null) return "";
        String temp = Normalizer.normalize(input, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(temp).replaceAll("")
                .toLowerCase()
                .replaceAll("đ", "d")
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("\\s+", "-");
    }
}
