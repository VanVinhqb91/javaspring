package vpasound.com.backend.sales.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.QuoteRequestEntity;
import vpasound.com.core.repository.QuoteRequestRepository;

@Controller
@RequestMapping("/backend/sales/quotes")
@RequiredArgsConstructor
public class AdminQuoteController {

    private final QuoteRequestRepository quoteRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách Yêu cầu báo giá
    @GetMapping("")
    public String listQuotes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ALL") String status,
            Model model
    ) {
        Page<QuoteRequestEntity> quotePage = "ALL".equals(status)
                ? quoteRepository.findAllByOrderByIdDesc(PageRequest.of(page, size))
                : quoteRepository.findAllByStatusOrderByIdDesc(status, PageRequest.of(page, size));

        model.addAttribute("quotePage", quotePage);
        model.addAttribute("quotes", quotePage.getContent());
        model.addAttribute("currentStatus", status);
        model.addAttribute("newCount", quoteRepository.countByStatus("NEW"));
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);

        return "backend/sales/quotes/list";
    }

    // 2. Trang Chi tiết Yêu cầu báo giá (View Quote)
    @GetMapping("/view/{id}")
    public String viewQuote(@PathVariable Long id, Model model) {
        QuoteRequestEntity quote = quoteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy yêu cầu báo giá ID: " + id));

        model.addAttribute("quote", quote);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/sales/quotes/view";
    }

    // 3. Cập nhật trạng thái & Ghi chú tư vấn kỹ thuật
    @PostMapping("/update")
    public String updateQuoteStatus(
            @RequestParam Long id,
            @RequestParam String status,
            @RequestParam(required = false) String adminNote,
            @RequestParam(defaultValue = "list") String redirectTo,
            RedirectAttributes redirectAttributes
    ) {
        QuoteRequestEntity entity = quoteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy yêu cầu báo giá!"));
        entity.setStatus(status);
        entity.setAdminNote(adminNote);
        quoteRepository.save(entity);

        redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật thông tin xử lý cho yêu cầu báo giá #" + id);

        if ("view".equals(redirectTo)) {
            return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/quotes/view/" + id);
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/quotes");
    }

    // 4. Xóa yêu cầu báo giá
    @PostMapping("/delete/{id}")
    public String deleteQuote(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        quoteRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa yêu cầu báo giá #" + id);
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/quotes");
    }
}
