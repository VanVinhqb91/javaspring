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
import vpasound.com.backend.contents.service.CmsBlockService;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.CmsBlockEntity;

@Controller
@AllArgsConstructor
@RequestMapping("/backend/contents/cms_block")
public class CmsBlockController {

	private final CmsBlockService cmsBlockService;
	private final SecretUrlKeyAdmin secretUrlKeyAdmin;
	
	@GetMapping("")
	public String listCmsBlock(Model model) {
		model.addAttribute("cmsBlocks", cmsBlockService.listAllCmsBlock());
		return "backend/contents/cms_block/list";
	}
	
	@GetMapping("/create")
	public String createCmsBlock(
			Model model	
	) {
		model.addAttribute("cmsObjects", new CmsBlockEntity());
		return "backend/contents/cms_block/create";
	}
	
	@PostMapping("/create")
	public String postCreateCmsBlock(
			@RequestParam(value = "action", required = true) String action,
			@ModelAttribute("cmsObjects") CmsBlockEntity cmsBlockEntity
	) {
		Integer id = cmsBlockService.createCmsBlock(cmsBlockEntity);
		
		if ("saveAndClose".equals(action)) {
			return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/cms_block");
		}
		return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/cms_block/update/"+id);
	}
	
	@GetMapping("/update/{id}")
	public String updateCmsBlock(
			@PathVariable Integer id, 
			Model model	
	) {
		model.addAttribute("cmsObjects", cmsBlockService.findCmsBlockById(id));
		return "backend/contents/cms_block/update";
	}
	
	@PostMapping("/update/{id}")
	public String updatePagePost(
			@PathVariable Integer id, 
			@RequestParam(value = "action", required = true) String action,
			@ModelAttribute("cmsObjects") CmsBlockEntity cmsBlockEntity,
			Model model
	) {
		cmsBlockService.updateCmsBlockById(cmsBlockEntity, id);
		if ("saveAndClose".equals(action)) {
			return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/cms_block");
		}
		return "redirect:" + secretUrlKeyAdmin.url("/backend/contents/cms_block/update/"+id);
	}
}
