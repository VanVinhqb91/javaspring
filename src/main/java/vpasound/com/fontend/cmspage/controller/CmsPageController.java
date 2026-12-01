package vpasound.com.fontend.cmspage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.dto.response.fontend.LoginFontendResponseDto;

@Controller
@RequiredArgsConstructor
public class CmsPageController {

	@GetMapping("/gioi-thieu.html")
	public String aboutPage(
			Model model
	) {
		return "fontend/cmspage/about";
	}
	
	@GetMapping("/du-an.html")
	public String projectPage(
			Model model
	) {
		return "fontend/cmspage/project";
	}
	
	@GetMapping("/lien-he.html")
	public String contactPage(
			Model model
	) {
		return "fontend/cmspage/contact";
	}
	
	@GetMapping("/tai-phan-mem.html")
	public String downloadPage(
			Model model
	) {
		return "fontend/cmspage/download";
	}
	
	@GetMapping("/tin-tuc.html")
	public String listNewsPage(
			Model model
	) {
		return "fontend/cmspage/list_news";
	}
	
	@GetMapping("/dich-vu.html")
	public String servicePage(
			Model model
	) {
		return "fontend/cmspage/service";
	}
}
