package vpasound.com.backend.systems.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.HomeSliderEntity;
import vpasound.com.core.repository.HomeSliderRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Controller
@RequestMapping("/backend/systems/home-slider")
@RequiredArgsConstructor
public class AdminHomeSliderController {
	
	private final HomeSliderRepository sliderRepository;
	private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    @GetMapping
    public String listSliders(@RequestParam(value = "editId", required = false) Long editId, Model model) {
        model.addAttribute("sliders", sliderRepository.findAllByOrderBySortOrderAscIdAsc());
        HomeSliderEntity formSlider = (editId != null)
                ? sliderRepository.findById(editId).orElse(new HomeSliderEntity())
                : new HomeSliderEntity();
        model.addAttribute("slider", formSlider);
        return "backend/systems/home_slider/list";
    }

    @PostMapping("/save")
    public String saveSlider(
            @ModelAttribute("slider") HomeSliderEntity slider,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            RedirectAttributes redirectAttributes
    ) {
        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String originalName = imageFile.getOriginalFilename();
                String ext = (originalName != null && originalName.contains("."))
                        ? originalName.substring(originalName.lastIndexOf("."))
                        : ".jpg";
                String fileName = "slider_" + UUID.randomUUID().toString().substring(0, 8) + ext;

                Path uploadDir = Paths.get("public/uploads/sliders");
                Files.createDirectories(uploadDir);
                Files.copy(imageFile.getInputStream(), uploadDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);

                slider.setImageUrl("/slider_image/" + fileName);
            } else if (slider.getId() != null && (slider.getImageUrl() == null || slider.getImageUrl().isBlank())) {
                sliderRepository.findById(slider.getId()).ifPresent(old -> slider.setImageUrl(old.getImageUrl()));
            }

            if (slider.getActive() == null) {
                slider.setActive(false);
            }
            sliderRepository.save(slider);
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu Slide thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi lưu Slide: " + e.getMessage());
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/systems/home-slider");
    }

    @PostMapping("/delete/{id}")
    public String deleteSlider(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        sliderRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa Slide #" + id);
        return "redirect:" + secretUrlKeyAdmin.url("/backend/systems/home-slider");
    }
}
