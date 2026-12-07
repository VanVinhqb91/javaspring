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
import vpasound.com.core.entity.CatalogSearchKeywordEntity;
import vpasound.com.core.repository.CatalogSearchKeywordRepository;

@Controller
@RequestMapping("/backend/marketings/search-terms")
@RequiredArgsConstructor
public class AdminSearchTermController {

	private final CatalogSearchKeywordRepository keywordRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách từ khóa tìm kiếm (Marketing -> Search Terms)
    @GetMapping("")
    public String listSearchTerms(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String filter,
            Model model
    ) {
        Page<CatalogSearchKeywordEntity> termPage = keywordRepository.searchAdminKeywords(
                keyword != null ? keyword.trim() : "", filter, PageRequest.of(page, size)
        );

        model.addAttribute("termPage", termPage);
        model.addAttribute("terms", termPage.getContent());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("currentFilter", filter);
        model.addAttribute("totalHits", keywordRepository.getTotalSearchHits());
        model.addAttribute("zeroResultCount", keywordRepository.countByLastResultCount(0));
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);

        return "backend/marketings/search_terms/list";
    }

    // 2. Thêm mới hoặc Cập nhật từ khóa (kèm Redirect URL)
    @PostMapping("/save")
    public String saveSearchTerm(
            @RequestParam(required = false) Long id,
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") Integer searchCount,
            @RequestParam(defaultValue = "0") Integer lastResultCount,
            @RequestParam(required = false) String redirectUrl,
            @RequestParam(defaultValue = "false") boolean displayInSuggested,
            RedirectAttributes redirectAttributes
    ) {
        try {
            String cleanKw = keyword.trim().replaceAll("\\s+", " ");
            String normalized = cleanKw.toLowerCase();

            CatalogSearchKeywordEntity entity = (id != null)
                    ? keywordRepository.findById(id).orElse(new CatalogSearchKeywordEntity())
                    : keywordRepository.findByNormalizedKeyword(normalized).orElse(new CatalogSearchKeywordEntity());

            entity.setKeyword(cleanKw);
            entity.setNormalizedKeyword(normalized);
            entity.setSearchCount(searchCount != null && searchCount > 0 ? searchCount : 1);
            entity.setLastResultCount(lastResultCount != null && lastResultCount >= 0 ? lastResultCount : 0);
            entity.setRedirectUrl(redirectUrl != null && !redirectUrl.isBlank() ? redirectUrl.trim() : null);
            entity.setDisplayInSuggested(displayInSuggested);
            if (entity.getId() == null) {
                entity.setLastSearchedAt(LocalDateTime.now());
            }

            keywordRepository.save(entity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu từ khóa \"" + cleanKw + "\" thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi lưu từ khóa: " + e.getMessage());
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/search-terms");
    }

    // 3. Xóa từ khóa
    @PostMapping("/delete/{id}")
    public String deleteSearchTerm(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        keywordRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa từ khóa tìm kiếm!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/search-terms");
    }
}
