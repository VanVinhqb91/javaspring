package vpasound.com.fontend.search.controller;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.CatalogSearchKeywordEntity;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.CatalogSearchKeywordRepository;
import vpasound.com.core.repository.ProductRepository;

@Controller
@RequiredArgsConstructor
public class SearchFrontendController {

    private final ProductRepository productRepository;
    private final CatalogSearchKeywordRepository keywordRepository;

    @GetMapping({"/tim-kiem", "/tim-kiem/{slug}"})
    @Transactional
    public String searchProducts(
            @PathVariable(name = "slug", required = false) String slug,
            @RequestParam(name = "keyword", required = false, defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) Integer minPrice,
            @RequestParam(required = false) Integer maxPrice,
            @RequestParam(defaultValue = "newest") String sort,
            Model model
    ) {
        // 1. Nếu người dùng truy cập bằng kiểu cũ ?keyword=... mà chưa có {slug} -> Tự động redirect sang URL thân thiện
        if ((slug == null || slug.isBlank()) && keyword != null && !keyword.isBlank()) {
            String friendlySlug = toFriendlySlug(keyword);
            if (!friendlySlug.isEmpty()) {
                return "redirect:/tim-kiem/" + friendlySlug;
            }
        }

        // 2. Chuẩn hóa từ khóa từ URL thân thiện (/tim-kiem/mixer-midas-m32 -> "mixer midas m32")
        String rawInput = (slug != null && !slug.isBlank()) ? slug : keyword;
        String cleanKw = rawInput.replace("-", " ").trim().replaceAll("\\s+", " ");
        String normalizedKw = cleanKw.toLowerCase();
        String keywordSlug = toFriendlySlug(cleanKw);

        // 3. Kiểm tra nếu từ khóa có cấu hình Redirect URL trong Admin -> Chuyển hướng ngay
        if (cleanKw.length() >= 2) {
            Optional<CatalogSearchKeywordEntity> existingOpt = keywordRepository.findByNormalizedKeyword(normalizedKw);
            if (existingOpt.isPresent()
                    && existingOpt.get().getRedirectUrl() != null
                    && !existingOpt.get().getRedirectUrl().isBlank()) {
                CatalogSearchKeywordEntity kwEntity = existingOpt.get();
                kwEntity.setSearchCount(kwEntity.getSearchCount() + 1);
                kwEntity.setLastSearchedAt(LocalDateTime.now());
                keywordRepository.save(kwEntity);
                return "redirect:" + kwEntity.getRedirectUrl().trim();
            }
        }

        // 4. Xử lý sắp xếp & truy vấn danh sách thiết bị
        Sort sortOption = switch (sort) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "bestseller" -> Sort.by(Sort.Direction.DESC, "qtySold");
            default -> Sort.by(Sort.Direction.DESC, "id");
        };

        Pageable pageable = PageRequest.of(page, size, sortOption);
        Page<ProductEntity> productPage = productRepository.searchFrontendProducts(cleanKw, minPrice, maxPrice, pageable);

        // 5. Lưu / Cộng dồn từ khóa an toàn bằng ON DUPLICATE KEY UPDATE
        if (cleanKw.length() >= 2 && page == 0 && minPrice == null && maxPrice == null) {
            keywordRepository.upsertSearchKeyword(cleanKw, normalizedKw, (int) productPage.getTotalElements());
        }

        // 6. Lấy danh sách từ khóa gợi ý phổ biến (khi không tìm thấy kết quả)
        List<CatalogSearchKeywordEntity> suggestedTerms = keywordRepository
                .findTop10ByDisplayInSuggestedTrueAndLastResultCountGreaterThanOrderBySearchCountDesc(0);

        model.addAttribute("keyword", cleanKw);
        model.addAttribute("keywordSlug", keywordSlug);
        model.addAttribute("productPage", productPage);
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("currentSort", sort);
        model.addAttribute("suggestedTerms", suggestedTerms);

        return "fontend/search/search_result";
    }

    // Helper chuyển chuỗi tiếng Việt thành URL slug thân thiện
    private String toFriendlySlug(String input) {
        if (input == null || input.isBlank()) return "";
        String temp = Normalizer.normalize(input, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(temp).replaceAll("")
                .toLowerCase()
                .replaceAll("đ", "d")
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-");
    }
}
