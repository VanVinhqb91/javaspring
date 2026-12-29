package vpasound.com.fontend.home.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.dto.response.fontend.HomeCategorySectionDto;
import vpasound.com.core.dto.response.fontend.LoginFontendResponseDto;
import vpasound.com.core.entity.BrandEntity;
import vpasound.com.core.entity.CategoryEntity;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.BrandRepository;
import vpasound.com.core.repository.CategoryRepository;
import vpasound.com.core.repository.HomeSliderRepository;
import vpasound.com.core.repository.NewsRepository;
import vpasound.com.core.repository.VideoYoutubeRepository;
import vpasound.com.core.repository.ProductRepository;
import vpasound.com.fontend.home.service.HomePageService;
import vpasound.com.fontend.product.service.ProductService;


@Controller
@RequiredArgsConstructor
public class HomePageController {
	
	private final HomePageService homePageService;
	private final RabbitTemplate rabbitTemplate;
	private final ProductService productService;
	private final CategoryRepository categoryRepository;
	private final BrandRepository brandRepository;
	private final ProductRepository productRepository;
	private final VideoYoutubeRepository videoYoutubeRepository;
	private final NewsRepository newsRepository;
	private final HomeSliderRepository sliderRepository;
	
	@Value("${app.rabbitmq.exchange}")
    private String exchange;
	
	@Value("${app.rabbitmq.routing-key}")
    private String routingKey;
	
	@GetMapping("/")
	public String homePage(HttpSession httpSession, Model model) {
		
		List<CategoryEntity> gridCats = categoryRepository.findHomeGridCategories();
		Map<Integer, CategoryEntity> homeCats = gridCats.stream()
		        .collect(Collectors.toMap(CategoryEntity::getHomePosition, c -> c, (a, b) -> a));

		BrandEntity paudioBrand = brandRepository.findBySlug("p-audio").orElse(null);
		if (paudioBrand != null) {
		    List<ProductEntity> paudioProducts = productRepository.findTop7ByBrandIdAndStatusOrderByIdDesc(paudioBrand.getId(), 1);
		    model.addAttribute("paudioBrand", paudioBrand);
		    model.addAttribute("paudioProducts", paudioProducts);
		}
		
		BrandEntity celestionBrand = brandRepository.findBySlug("celestion").orElse(null);
		if (celestionBrand != null) {
		    List<ProductEntity> celestionProducts = productRepository.findTop8ByBrandIdAndStatusOrderByIdDesc(celestionBrand.getId(), 1);
		    model.addAttribute("celestionBrand", celestionBrand);
		    model.addAttribute("celestionProducts", celestionProducts);
		}
		
		BrandEntity faitalBrand = brandRepository.findBySlug("faital-pro").orElse(null); // Hoặc findBySlug("faital-pro")
		if (faitalBrand != null) {
		    List<ProductEntity> faitalProducts = productRepository.findTop8ByBrandIdAndStatusOrderByIdDesc(faitalBrand.getId(), 1);
		    model.addAttribute("faitalBrand", faitalBrand);
		    model.addAttribute("faitalProducts", faitalProducts);
		}
		
		BrandEntity faneBrand = brandRepository.findBySlug("fane-audio").orElse(null);
		if (faneBrand != null) {
		    List<ProductEntity> faneProducts = productRepository.findTop8ByBrandIdAndStatusOrderByIdDesc(faneBrand.getId(), 1);
		    model.addAttribute("faneBrand", faneBrand);
		    model.addAttribute("faneProducts", faneProducts);
		}
		
		List<CategoryEntity> rootCategories = categoryRepository.findAllRootCategories();
		List<HomeCategorySectionDto> categorySections = new ArrayList<>();

		for (CategoryEntity root : rootCategories) {
		    List<CategoryEntity> subs = categoryRepository.findSubCategoriesByParentId(root.getId());

		    // Gom ID của danh mục cha và toàn bộ danh mục con để lấy sản phẩm
		    List<Integer> allCatIds = new ArrayList<>();
		    allCatIds.add(root.getId());
		    for (CategoryEntity sub : subs) {
		        allCatIds.add(sub.getId());
		    }

		    List<ProductEntity> sectionProducts = productRepository.findTop9ByCategoryIds(allCatIds, PageRequest.of(0, 9));

		    // Chỉ hiển thị khối nếu danh mục đó đã có sản phẩm
		    if (!sectionProducts.isEmpty()) {
		        categorySections.add(HomeCategorySectionDto.builder()
		                .parentCategory(root)
		                .subCategories(subs)
		                .products(sectionProducts)
		                .build());
		    }
		}
		
		model.addAttribute("webTitle", homePageService.getConfigByKey("web_title"));
		model.addAttribute("title", "TRANG CHỦ");
		model.addAttribute("bestProducts", productService.getBestProductHomePage());
		model.addAttribute("brands", homePageService.listAllBrand());
		
		model.addAttribute("latestNews", newsRepository.findTop4ByStatusOrderByIsFeaturedDescCreatedAtDesc(1));
		model.addAttribute("categorySections", categorySections);
		model.addAttribute("homeCats", homeCats);
		model.addAttribute("totalCategoryCount", categoryRepository.countByStatus(1));
		model.addAttribute("featuredCategories", gridCats);
		model.addAttribute("videos", videoYoutubeRepository.findAllByStatusOrderByOrderByAscIdDesc(1));
		model.addAttribute("heroSliders", sliderRepository.findByActiveTrueOrderBySortOrderAscIdAsc());

		return "fontend/homepage";
	}
	
	@PostMapping("/fontend/login")
	public String postLogin(
		@ModelAttribute(value = "formLogin") LoginFontendResponseDto user,
		HttpSession httpSession
	) {
		try {
			String username = homePageService.login(user.getEmail(), user.getPassword());
			
			System.out.println("1. [Controller] Nhận yêu cầu đăng ký cho: " + user.getEmail());
			rabbitTemplate.convertAndSend(exchange, routingKey, user);
	        System.out.println("2. [Controller] Đã bắn tin nhắn vào RabbitMQ. Trả kết quả ngay cho User!");
	        
			if (username != null)
				httpSession.setAttribute("userCustomer", username);
		} catch (Exception e) {
			e.getMessage();
		}
		return "redirect:/";
	}
	
	@GetMapping("/chatbox")
	public String chatBox() {
		return "/fontend/chatbox";
	}
}
