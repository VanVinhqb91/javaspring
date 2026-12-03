package vpasound.com.fontend.category.controller;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
import vpasound.com.core.entity.CategoryEntity;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.CategoryRepository;
import vpasound.com.core.repository.ProductRepository;

@Controller
@RequiredArgsConstructor
public class CateController {

	private final CategoryRepository categoryRepository;
	private final ProductRepository productRepository;

	// 1. ĐƯỜNG DẪN MỚI: /danh-muc -> Hiển thị TẤT CẢ sản phẩm & Active nút "Tất Cả Thiết Bị"
	@GetMapping("/danh-muc")
	public String listAllProducts(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "newest") String sort,
			Model model
	) {
		Sort sortOption = getSortOption(sort);
		Pageable pageable = PageRequest.of(page, size, sortOption);

		// Lấy tất cả sản phẩm có status = 1
		Page<ProductEntity> productPage = productRepository.findAllByStatus(1, pageable);
		List<CategoryEntity> allParentCategories = categoryRepository.findAllByParentIsNullAndStatus(1);

		model.addAttribute("currentCategory", null); // Đặt null để active nút SYS-ALL
		model.addAttribute("allCategories", allParentCategories);
		model.addAttribute("productPage", productPage);
		model.addAttribute("products", productPage.getContent());
		model.addAttribute("currentSort", sort);

		return "fontend/categories/cate_list";
	}
		
	@GetMapping("/danh-muc/{slug}-sid{id}.html")
	public String listCategory(
			@PathVariable String slug,
			@PathVariable Integer id,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "15") int size,
			@RequestParam(defaultValue = "newest") String sort,
			Model model
	) {
		// 1. Lấy thông tin danh mục đang xem
		CategoryEntity currentCategory = categoryRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Không tìm thấy danh mục id: " + id));

		// 2. Gom ID danh mục hiện tại + ID các danh mục con trực tiếp (y hệt cách trang /san-pham)
		Set<Integer> searchCategoryIds = new LinkedHashSet<>();
		searchCategoryIds.add(currentCategory.getId());

		if (currentCategory.getChildren() != null) {
			for (CategoryEntity child : currentCategory.getChildren()) {
				searchCategoryIds.add(child.getId());
			}
		}

		// 4. Lấy sản phẩm theo danh sách ID đã gom
		Sort sortOption = getSortOption(sort);
		Pageable pageable = PageRequest.of(page, size, sortOption);
		Page<ProductEntity> productPage = productRepository.findAllByCategoryIdInAndStatus(searchCategoryIds, 1, pageable);

		// 5. Lấy toàn bộ danh mục cha hiển thị thanh điều hướng trên đầu
		List<CategoryEntity> allParentCategories = categoryRepository.findAllByParentIsNullAndStatus(1);

		model.addAttribute("currentCategory", currentCategory);
		model.addAttribute("allCategories", allParentCategories);
		model.addAttribute("productPage", productPage);
		model.addAttribute("products", productPage.getContent());
		model.addAttribute("currentSort", sort);

		return "fontend/categories/cate_list";
	}
	
	private Sort getSortOption(String sort) {
	    if ("bestseller".equals(sort)) {
	        return Sort.by(Sort.Direction.DESC, "qtySold");
	    } else if ("price_asc".equals(sort)) {
	        return Sort.by(Sort.Direction.ASC, "price");
	    } else if ("price_desc".equals(sort)) {
	        return Sort.by(Sort.Direction.DESC, "price");
	    } else {
	        return Sort.by(Sort.Direction.DESC, "createdAt");
	    }
	}
}
