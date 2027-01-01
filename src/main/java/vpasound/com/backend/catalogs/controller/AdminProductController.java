package vpasound.com.backend.catalogs.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import vpasound.com.backend.catalogs.service.BrandService;
import vpasound.com.backend.catalogs.service.CategoryService;
import vpasound.com.backend.catalogs.service.ProductService;
import vpasound.com.backend.systems.service.SettingService;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.dto.response.backend.CategoryResponseDto;
import vpasound.com.core.entity.BrandEntity;
import vpasound.com.core.entity.CategoryAttributeEntity;
import vpasound.com.core.entity.ProductAttributeValueEntity;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.CategoryAttributeRepository;
import vpasound.com.core.repository.CategoryRepository;
import vpasound.com.core.repository.ProductMediaRepository;
import vpasound.com.core.entity.CategoryEntity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/backend/catalogs/product")
@RequiredArgsConstructor
public class AdminProductController {
	
	@Value("${upload.path_products}")
	private String uploadDirProduct;
	private final SettingService settingService;
	private final ProductService productService;
	private final CategoryService categoryService;
	private final BrandService brandService;
	private final SecretUrlKeyAdmin secretUrlKeyAdmin;
	private final CategoryRepository categoryRepository;
	private final CategoryAttributeRepository attributeRepository;
	private final ProductMediaRepository productMediaRepository;
	
	@GetMapping("")
	public String getProduct(
		@RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size,
        @RequestParam(value = "sortBy", defaultValue = "id") String sortBy,
        @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir,
		Model model
	) {
		String webName = settingService.getSettingByKey("web_name").get().getSettingValue();
		String webVersion = settingService.getSettingByKey("web_version").get().getSettingValue();
		
		Page<ProductEntity> proPage = productService.getAllProduct(page, size, sortBy, sortDir);
		model.addAttribute("web_name", webName);
		model.addAttribute("web_version", webVersion);
		model.addAttribute("products", proPage);
		model.addAttribute("total_pro", productService.totalProduct());
		
		model.addAttribute("currentPage", page);
		model.addAttribute("totalPages", proPage.getTotalPages());
		model.addAttribute("totalItems", proPage.getTotalElements());
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("size", size);
        model.addAttribute("reverseSortDir", sortDir.equalsIgnoreCase("asc") ? "desc" : "asc");
		
		return "/backend/catalogs/product/list";
	}
	
	@GetMapping("/create")
	public String addProduct(Model model) {
		String webName = settingService.getSettingByKey("web_name").get().getSettingValue();
		String webVersion = settingService.getSettingByKey("web_version").get().getSettingValue();
		
		model.addAttribute("web_name", webName);
		model.addAttribute("web_version", webVersion);
		model.addAttribute("createProduct", new ProductEntity());
		
		List<CategoryResponseDto> flatCategory = categoryService.getFlattenedCategoryTree();
		model.addAttribute("flatCate", flatCategory);
		
		List<BrandEntity> brands = brandService.getAllBrand();
		model.addAttribute("brands", brands);
		
		return "/backend/catalogs/product/create";
	}
	
	@PostMapping("/create")
	public String createProduct(
			@RequestParam(name="image-file") MultipartFile file,
			@RequestParam(value="action", required = true) String action, 
			@ModelAttribute("createProduct") ProductEntity product
	) throws IOException {
		try {
			StringBuilder fileNames = new StringBuilder();
	        Path fileNameAndPath = Paths.get(uploadDirProduct, file.getOriginalFilename());
	        fileNames.append(file.getOriginalFilename());
	        Files.write(fileNameAndPath, file.getBytes());
        } catch (IOException e) {
        		e.printStackTrace();
        }
		
		if (product.getOriginalPrice() != null && product.getPrice() != null 
		        && product.getOriginalPrice() > 0 && product.getPrice() >= product.getOriginalPrice()) {
		    throw new IllegalArgumentException("Giá bán phải nhỏ hơn giá niêm yết!");
		}
		
		String imgFile = file.getOriginalFilename().isEmpty() ? "product_image/product_default.png" : file.getOriginalFilename();
		int status = product.getStatus() == null ? 0 : 1;
		product.setUrlImage("product_image/" + imgFile);
		product.setStatus(status);
		productService.createProduct(product);
		
		if ("saveAndClose".equals(action)) {
			return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/product");
        }
		return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/product/create");
	}
	
	@GetMapping("/update/{id}")
	public String updateProduct(@PathVariable Long id, Model model) {
	    ProductEntity productUpdate = productService.findById(id);
	    Map<Long, ProductAttributeValueEntity> existingValuesMap = new HashMap<>();
	    if (productUpdate.getAttributeValues() != null) {
	        for (ProductAttributeValueEntity val : productUpdate.getAttributeValues()) {
	            if (val.getAttribute() != null) {
	                existingValuesMap.put(val.getAttribute().getId(), val);
	            }
	        }
	    }
	    Set<Integer> allCategoryIds = new LinkedHashSet<>();
	    if (productUpdate.getCategoryId() != null) {
	        Integer currentCatId = productUpdate.getCategoryId();
	        allCategoryIds.add(currentCatId);
	        CategoryEntity currentCat = categoryRepository.findById(currentCatId).orElse(null);
	        while (currentCat != null && currentCat.getParent() != null) {
	            currentCat = currentCat.getParent();
	            allCategoryIds.add(currentCat.getId());
	        }
	    }
	    List<ProductAttributeValueEntity> mergedList = new ArrayList<>();
	    if (!allCategoryIds.isEmpty()) {
	        List<CategoryAttributeEntity> allAttributes = attributeRepository
	                .findByCategoryIdInOrderByDisplayOrderAsc(new ArrayList<Integer>(allCategoryIds));
	        for (CategoryAttributeEntity attr : allAttributes) {
	            if (existingValuesMap.containsKey(attr.getId())) {
	                mergedList.add(existingValuesMap.get(attr.getId()));
	            } else {
	                ProductAttributeValueEntity emptyVal = new ProductAttributeValueEntity();
	                emptyVal.setAttribute(attr);
	                emptyVal.setProduct(productUpdate);
	                mergedList.add(emptyVal);
	            }
	        }
	    }
	    productUpdate.setAttributeValues(mergedList);
	    model.addAttribute("updateProduct", productUpdate);
	    List<CategoryResponseDto> flatCategory = categoryService.getFlattenedCategoryTree();
	    model.addAttribute("flatCate", flatCategory);
	    model.addAttribute("id", id);
	    List<BrandEntity> brands = brandService.getAllBrand();
	    model.addAttribute("brands", brands);
	    model.addAttribute("mediaList", productMediaRepository.findByProductIdOrderBySortOrderAscIdAsc(id));

	    return "backend/catalogs/product/update";
	}

	@PostMapping("/update/{id}")
	public String postUpdateProduct(
			@PathVariable Long id,
			@RequestParam(name = "image-file", required = false) MultipartFile file,
			@RequestParam(value = "action", required = true) String action,
			@ModelAttribute("updateProduct") ProductEntity product,
			@RequestParam(name = "status-product", defaultValue = "0") String statusProduct,
			@RequestParam(value = "galleryUrls", required = false) List<String> galleryUrls,
			RedirectAttributes redirectAttributes
	) throws IOException {
		
		// 1. Kiểm tra điều kiện Giá bán < Giá niêm yết (trả thông báo đẹp về form thay vì lỗi 500)
		if (product.getOriginalPrice() != null && product.getPrice() != null 
				&& product.getOriginalPrice() > 0 && product.getPrice() >= product.getOriginalPrice()) {
			redirectAttributes.addFlashAttribute("errorMessage", "Giá bán phải nhỏ hơn giá niêm yết.");
			return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/product/update/" + id);
		}

		// 2. Chỉ upload và cập nhật đường dẫn ảnh khi Admin có chọn file mới
		if (file != null && !file.isEmpty() && file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank()) {
			try {
				Path fileNameAndPath = Paths.get(uploadDirProduct, file.getOriginalFilename());
				Files.write(fileNameAndPath, file.getBytes());
				product.setUrlImage("product_image/" + file.getOriginalFilename());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

		product.setStatus("1".equals(statusProduct) ? 1 : 0);
		productService.updateProduct(id, product, galleryUrls);
		redirectAttributes.addFlashAttribute("successMessage", "Cập nhật sản phẩm thành công!");
		
		if ("updateAndClose".equals(action)) {
			return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/product");
		}
		return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/product/update/" + id);
	}
	
	@GetMapping("/delete/{id}")
	public String deleteProduct(@PathVariable Long id) {
		productService.deleteProduct(id);
		return "redirect:" + secretUrlKeyAdmin.url("/backend/catalogs/product");
	}
}
