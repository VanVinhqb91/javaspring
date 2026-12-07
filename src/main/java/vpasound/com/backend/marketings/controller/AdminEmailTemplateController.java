package vpasound.com.backend.marketings.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import vpasound.com.backend.marketings.service.EmailTemplateService;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.EmailTemplateEntity;
import vpasound.com.core.repository.EmailTemplateRepository;

@Controller
@RequestMapping("/backend/marketings/email-templates")
@RequiredArgsConstructor
public class AdminEmailTemplateController {

    private final EmailTemplateRepository templateRepository;
    private final EmailTemplateService emailTemplateService;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách mẫu Email
    @GetMapping("")
    public String listTemplates(Model model) {
        model.addAttribute("templates", emailTemplateService.getAllOrInitDefaults());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/marketings/email_templates/list";
    }

    // 2. Form Thêm mới mẫu Email
    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("template", new EmailTemplateEntity());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/marketings/email_templates/form";
    }

    // 3. Form Chỉnh sửa mẫu Email
    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        EmailTemplateEntity tpl = templateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy mẫu email ID: " + id));
        model.addAttribute("template", tpl);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/marketings/email_templates/form";
    }

    // 4. Lưu mẫu Email
    @PostMapping("/save")
    public String saveTemplate(
            @ModelAttribute("template") EmailTemplateEntity formTpl,
            RedirectAttributes redirectAttributes
    ) {
        try {
            EmailTemplateEntity entity = (formTpl.getId() != null)
                    ? templateRepository.findById(formTpl.getId()).orElse(new EmailTemplateEntity())
                    : new EmailTemplateEntity();

            entity.setTemplateCode(formTpl.getTemplateCode().trim().toUpperCase().replaceAll("\\s+", "_"));
            entity.setTemplateName(formTpl.getTemplateName().trim());
            entity.setSubject(formTpl.getSubject().trim());
            entity.setContentHtml(formTpl.getContentHtml());
            entity.setVariablesHint(formTpl.getVariablesHint());

            EmailTemplateEntity saved = templateRepository.save(entity);
            redirectAttributes.addFlashAttribute("successMessage", "You saved the email template.");
            return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/email-templates/edit/" + saved.getId());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi lưu mẫu email: " + e.getMessage());
            return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/email-templates");
        }
    }

    // 5. Gửi thử Email Test qua SMTP
    @PostMapping("/send-test")
    public String sendTestEmail(
            @RequestParam Long templateId,
            @RequestParam String testEmail,
            RedirectAttributes redirectAttributes
    ) {
        try {
            EmailTemplateEntity tpl = templateRepository.findById(templateId)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy mẫu email!"));

            Map<String, String> sampleVars = new HashMap<>();
            sampleVars.put("customer_name", "Anh Nguyễn Văn A (Khách Test)");
            sampleVars.put("order_code", "100088");
            sampleVars.put("invoice_code", "INV-000015");
            sampleVars.put("shipment_code", "SHP-000012");
            sampleVars.put("carrier_name", "Viettel Post");
            sampleVars.put("tracking_number", "VTP89234199");
            sampleVars.put("grand_total", "11.500.000 đ");
            sampleVars.put("payment_method", "Chuyển khoản ngân hàng");
            sampleVars.put("shipping_address", "Đồng Hới, Quảng Trị");

            emailTemplateService.sendTemplateEmail(testEmail.trim(), tpl.getTemplateCode(), sampleVars);
            redirectAttributes.addFlashAttribute("successMessage", "Đã gửi email test thành công tới hộp thư: " + testEmail);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi gửi email test: " + e.getMessage());
        }
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/email-templates/edit/" + templateId);
    }

    // 6. Xóa mẫu Email
    @PostMapping("/delete/{id}")
    public String deleteTemplate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        templateRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa mẫu email!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/email-templates");
    }
}
