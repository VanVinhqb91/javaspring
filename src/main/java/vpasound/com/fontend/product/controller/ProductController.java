package vpasound.com.fontend.product.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.criteria.Predicate;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import lombok.RequiredArgsConstructor;
import vpasound.com.backend.catalogs.service.BrandService;
import vpasound.com.core.dto.response.fontend.ProductViewKafkaResponseDto;
import vpasound.com.core.entity.BrandEntity;
import vpasound.com.core.entity.CategoryEntity;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.entity.ProductMediaEntity;
import vpasound.com.core.entity.ProductReviewEntity;
import vpasound.com.core.repository.CategoryRepository;
import vpasound.com.core.repository.ProductMediaRepository;
import vpasound.com.core.repository.ProductRepository;
import vpasound.com.core.repository.ProductReviewRepository;
import vpasound.com.core.service.KafkaService;
import vpasound.com.fontend.product.service.ProductService;

import org.springframework.data.jpa.domain.Specification;

@Controller("frontendProductController")
@RequiredArgsConstructor
public class ProductController {
	public final ProductService productService;
	public final KafkaService kafkaService;
	public final ProductRepository productRepository;
	public final CategoryRepository categoryRepository;
	public final BrandService brandService;
	public final ProductReviewRepository productReviewRepository;
	public final ProductMediaRepository productMediaRepository;
	
	@GetMapping("/san-pham")
	public String listProducts(
	        @RequestParam(defaultValue = "0") int page,
	        @RequestParam(defaultValue = "12") int size,
	        @RequestParam(defaultValue = "newest") String sort,
	        @RequestParam(required = false) List<Integer> categoryIds,
	        @RequestParam(required = false) List<String> brandIds,
	        @RequestParam(required = false) Integer minPrice,
	        @RequestParam(required = false) Integer maxPrice,
	        Model model) {

	    // 1. Xử lý sắp xếp
	    Sort sortOption = switch (sort) {
	        case "bestseller" -> Sort.by(Sort.Direction.DESC, "qtySold");
	        case "price_asc"  -> Sort.by(Sort.Direction.ASC, "price");
	        case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
	        default           -> Sort.by(Sort.Direction.DESC, "createdAt");
	    };

	    // 2. Gom ID danh mục cha được chọn + toàn bộ ID danh mục con bên dưới
	    Set<Integer> searchCategoryIds = new HashSet<>();
	    if (categoryIds != null && !categoryIds.isEmpty()) {
	        searchCategoryIds.addAll(categoryIds);
	        
	        // Tìm tất cả danh mục con thuộc các danh mục cha đang được tick
	        List<CategoryEntity> selectedParents = categoryRepository.findAllById(categoryIds);
	        for (CategoryEntity parent : selectedParents) {
	            if (parent.getChildren() != null) { // Đổi tên getter nếu trong CategoryEntity đặt khác (VD: getSubCategories())
	                for (CategoryEntity child : parent.getChildren()) {
	                    searchCategoryIds.add(child.getId());
	                }
	            }
	        }
	    }

	 // Xây dựng Specification kết hợp: Danh mục + Thương hiệu + Khoảng giá
	    Specification<ProductEntity> spec = (root, query, cb) -> {
	        List<Predicate> predicates = new ArrayList<>();
	        predicates.add(cb.equal(root.get("status"), 1));

	        if (!searchCategoryIds.isEmpty()) {
	            predicates.add(root.get("categoryId").in(searchCategoryIds));
	        }
	        if (brandIds != null && !brandIds.isEmpty()) {
	            predicates.add(root.get("brandId").in(brandIds));
	        }
	        // Lọc theo giá tối thiểu (price >= minPrice)
	        if (minPrice != null && minPrice > 0) {
	            predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
	        }
	        // Lọc theo giá tối đa (price <= maxPrice)
	        if (maxPrice != null && maxPrice > 0) {
	            predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
	        }
	        return cb.and(predicates.toArray(new Predicate[0]));
	    };

	    Pageable pageable = PageRequest.of(page, size, sortOption);
	    Page<ProductEntity> productPage = productRepository.findAll(spec, pageable);

	    // 4. Chỉ lấy danh mục CHA đưa ra giao diện bộ lọc
	    List<CategoryEntity> parentCategories = categoryRepository.findAllByParentIsNullAndStatus(1);
	    List<BrandEntity> filterBrands = brandService.getAllBrand();

	    model.addAttribute("productPage", productPage);
	    model.addAttribute("products", productPage.getContent());
	    model.addAttribute("currentSort", sort);
	    model.addAttribute("selectedCategoryIds", categoryIds != null ? categoryIds : Collections.emptyList());
	    model.addAttribute("filterCategories", parentCategories);
	    model.addAttribute("selectedBrandIds", brandIds != null ? brandIds : Collections.emptyList());
	    model.addAttribute("filterBrands", filterBrands);
	    model.addAttribute("minPrice", minPrice);
	    model.addAttribute("maxPrice", maxPrice);

	    return "fontend/products/product_list";
	}

	
	@GetMapping("/san-pham/{slug}-sid{id}.html")
	public String viewProduct(
			@PathVariable String slug,
			@PathVariable Long id,
			Model model
	) {
		// Trong hàm getProductDetail(@PathVariable Long id, Model model)
		List<ProductReviewEntity> reviews = productReviewRepository
		        .findAllByProductIdAndParentIdIsNullAndStatusOrderByCreatedAtDesc(id, 1);
		
		Double avgRating = productReviewRepository.getAverageRatingByProductId(id);

		model.addAttribute("reviews", reviews);
		model.addAttribute("reviewCount", reviews.size());
		model.addAttribute("avgRating", avgRating != null ? String.format("%.1f", avgRating) : "5.0");

		
		ProductEntity product = productService.getProductById(id);
		
		List<ProductEntity> relatedProducts = productRepository
		        .findTop5ByCategoryIdAndIdNotAndStatus(product.getCategoryId(), id, 1);
		
		model.addAttribute("relatedProducts", relatedProducts);
		model.addAttribute("product", product);
		
		// Lấy danh sách ảnh phụ của sản phẩm từ bảng product_media
		List<ProductMediaEntity> mediaList = productMediaRepository.findByProductIdOrderBySortOrderAscIdAsc(product.getId());
		model.addAttribute("mediaList", mediaList);

		
		return "fontend/products/product_detail";
	}
	
	@PostMapping("/product/api/tracking/activity")
	@ResponseBody
	public String trackingActivity(@RequestBody ProductViewKafkaResponseDto event) {
		if (event.getTimestamp() == null) {
			event.setTimestamp(LocalDateTime.now().toString());
		}
		String stringKey = event.getUserId() != null ? String.valueOf(event.getUserId()) : "GUEST";

		kafkaService.sendActivity("vpa_tracking_activity", stringKey, event);
		return "Da gui len Kafka thanh cong";
	}
}
