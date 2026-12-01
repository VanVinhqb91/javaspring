package vpasound.com.backend.contents.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import lombok.AllArgsConstructor;
import vpasound.com.backend.contents.service.LandingPageService;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.LandingPageEntity;

@Controller
@AllArgsConstructor
@RequestMapping("/backend/contents/page")
public class LandingPageController {

	private final LandingPageService landingPageService;
	private final SecretUrlKeyAdmin secretUrlKeyAdmin;
	
	@GetMapping("")
	public String listPage(Model model) {
		model.addAttribute("pages", landingPageService.listAllPage());
		return "backend/contents/page/list";
	}
	
	@GetMapping("/create")
	public String pageCreate(
			Model model
	) {
		model.addAttribute("pageObjects", new LandingPageEntity());
		return "backend/contents/page/create";
	}
	
	@PostMapping("/create")
	public String pageCreatePost(
			@RequestParam(value = "action", required = true) String action,
			@ModelAttribute("pageObjects") LandingPageEntity landingPageEntity,
			Model model
	) {
		landingPageService.createPage(landingPageEntity);
		if ("saveAndClose".equals(action)) {
			return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/page");
		}
		return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/page/create");
	}
	
	@GetMapping("/update/{id}")
	public String updatePage(
			@PathVariable Integer id, 
			Model model	
	) {
		model.addAttribute("pageObjects", landingPageService.findPageById(id));
		return "backend/contents/page/update";
	}
	
	@PostMapping("/update/{id}")
	public String updatePagePost(
			@PathVariable Integer id, 
			@RequestParam(value = "action", required = true) String action,
			@ModelAttribute("pageObjects") LandingPageEntity landingPageEntity,
			Model model
	) {
		landingPageService.updatePageById(landingPageEntity, id);
		if ("saveAndClose".equals(action)) {
			return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/page");
		}
		return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/page/update/" + id);
	}
}
