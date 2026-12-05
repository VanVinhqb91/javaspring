package vpasound.com.fontend.brand.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.BrandEntity;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.BrandRepository;
import vpasound.com.core.repository.ProductRepository;

@Controller
@RequiredArgsConstructor
public class BrandFrontendController {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;

    @GetMapping("/thuong-hieu")
    public String listAllBrands(Model model) {
        List<BrandEntity> brands = brandRepository.findAllByStatusOrderByOrderByAscNameAsc(1);
        model.addAttribute("brands", brands);
        return "fontend/brand/brand_list";
    }
    
    @GetMapping("/thuong-hieu/{slug}")
    public String viewBrandProducts(
            @PathVariable String slug,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) Integer minPrice,
            @RequestParam(required = false) Integer maxPrice,
            @RequestParam(defaultValue = "newest") String sort,
            Model model
    ) {
        BrandEntity brand = brandRepository.findBySlug(slug).orElse(null);
        if (brand == null || brand.getStatus() == null || brand.getStatus() != 1) {
            return "redirect:/danh-muc";
        }

        Sort sortOption = switch (sort) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "bestseller" -> Sort.by(Sort.Direction.DESC, "qtySold");
            default -> Sort.by(Sort.Direction.DESC, "id");
        };

        Pageable pageable = PageRequest.of(page, size, sortOption);
        Page<ProductEntity> productPage = productRepository.findProductsByBrandFilter(
                brand.getId(), minPrice, maxPrice, pageable
        );

        model.addAttribute("brand", brand);
        model.addAttribute("productPage", productPage);
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("currentSort", sort);

        return "fontend/brand/brand_detail";
    }
}
