package vpasound.com.backend.marketings.controller;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.UrlRewriteEntity;
import vpasound.com.core.repository.UrlRewriteRepository;

@Controller
@RequestMapping("/backend/marketings/seo/url-rewrites")
@RequiredArgsConstructor
public class AdminUrlRewriteController {

    private final UrlRewriteRepository urlRewriteRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách URL Rewrites
    @GetMapping("")
    public String listUrlRewrites(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            Model model
    ) {
        Page<UrlRewriteEntity> rewritePage = urlRewriteRepository.searchRewrites(
                keyword != null ? keyword.trim() : "", PageRequest.of(page, size)
        );
        model.addAttribute("rewritePage", rewritePage);
        model.addAttribute("rewrites", rewritePage.getContent());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/marketings/seo/url_rewrites";
    }

    // 2. Thêm mới / Cập nhật URL Rewrite
    @PostMapping("/save")
    public String saveUrlRewrite(
            @RequestParam(required = false) Long id,
            @RequestParam(defaultValue = "custom") String entityType,
            @RequestParam String requestPath,
            @RequestParam String targetPath,
            @RequestParam(defaultValue = "301") Integer redirectType,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        try {
            // Đảm bảo luôn bắt đầu bằng dấu /
            String cleanReq = requestPath.trim();
            if (!cleanReq.startsWith("/")) cleanReq = "/" + cleanReq;

            String cleanTarget = targetPath.trim();
            if (!cleanTarget.startsWith("/") && !cleanTarget.startsWith("http")) {
                cleanTarget = "/" + cleanTarget;
            }

            if (cleanReq.equalsIgnoreCase(cleanTarget)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Request Path và Target Path không được giống nhau (tránh vòng lặp chuyển hướng)!");
                return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/seo/url-rewrites");
            }

            UrlRewriteEntity entity = (id != null)
                    ? urlRewriteRepository.findById(id).orElse(new UrlRewriteEntity())
                    : new UrlRewriteEntity();

            entity.setEntityType(entityType);
            entity.setRequestPath(cleanReq);
            entity.setTargetPath(cleanTarget);
            entity.setRedirectType(redirectType);
            entity.setDescription(description != null ? description.trim() : "");
            if (entity.getId() == null) {
                entity.setCreatedAt(LocalDateTime.now());
            }

            urlRewriteRepository.save(entity);
            redirectAttributes.addFlashAttribute("successMessage", "The URL Rewrite has been saved.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi lưu URL Rewrite (có thể Request Path đã tồn tại): " + e.getMessage());
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/seo/url-rewrites");
    }

    // 3. Xóa URL Rewrite
    @PostMapping("/delete/{id}")
    public String deleteUrlRewrite(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        urlRewriteRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "The URL Rewrite has been deleted.");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/seo/url-rewrites");
    }
}
