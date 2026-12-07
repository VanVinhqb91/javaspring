package vpasound.com.backend.marketings.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import vpasound.com.backend.marketings.service.EmailTemplateService;
import vpasound.com.core.entity.EmailTemplateEntity;
import vpasound.com.core.repository.EmailTemplateRepository;

@Service
@RequiredArgsConstructor
public class EmailTemplateServiceImpl implements EmailTemplateService{
	
	private final EmailTemplateRepository templateRepository;
    private final JavaMailSender mailSender;

    @Override
    public List<EmailTemplateEntity> getAllOrInitDefaults() {
        if (templateRepository.count() == 0) {
            createDefaultTemplates();
        }
        return templateRepository.findAll();
    }

    @Override
    public String renderContent(String templateText, Map<String, String> variables) {
        if (templateText == null) return "";
        String result = templateText;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue() != null ? entry.getValue() : "");
        }
        return result;
    }

    @Override
    public void sendTemplateEmail(String toEmail, String templateCode, Map<String, String> variables) throws Exception {
        EmailTemplateEntity tpl = templateRepository.findByTemplateCode(templateCode)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy mẫu email: " + templateCode));

        String finalSubject = renderContent(tpl.getSubject(), variables);
        String finalHtml = renderContent(tpl.getContentHtml(), variables);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom("sales@vpasound.com", "VPA Sound & Lighting");
        helper.setTo(toEmail);
        helper.setSubject(finalSubject);
        helper.setText(finalHtml, true);

        mailSender.send(message);
    }

    private void createDefaultTemplates() {
        EmailTemplateEntity newOrder = new EmailTemplateEntity();
        newOrder.setTemplateCode("NEW_ORDER");
        newOrder.setTemplateName("New Order Confirmation (Xác nhận đơn hàng mới)");
        newOrder.setSubject("Xác nhận đơn hàng #VPA-{{order_code}} tại VPA Sound & Lighting");
        newOrder.setVariablesHint("{{customer_name}}, {{order_code}}, {{grand_total}}, {{shipping_address}}, {{payment_method}}");
        newOrder.setContentHtml(buildBaseLayout(
                "XÁC NHẬN ĐƠN HÀNG MỚI",
                "<p>Xin chào <strong>{{customer_name}}</strong>,</p>" +
                "<p>Cảm ơn quý khách đã tin tưởng đặt mua thiết bị âm thanh & ánh sáng tại <strong>VPA Sound & Lighting</strong>. Đơn hàng <strong>#VPA-{{order_code}}</strong> của quý khách đã được tiếp nhận và đang được bộ phận kỹ thuật kiểm tra.</p>" +
                "<div style='background:#f8f9fa;border-left:4px solid #dc2626;padding:14px;margin:16px 0;'>" +
                "<p style='margin:4px 0;'><strong>Mã đơn hàng:</strong> #VPA-{{order_code}}</p>" +
                "<p style='margin:4px 0;'><strong>Tổng thanh toán:</strong> <span style='color:#dc2626;font-weight:bold;'>{{grand_total}}</span></p>" +
                "<p style='margin:4px 0;'><strong>Phương thức:</strong> {{payment_method}}</p>" +
                "<p style='margin:4px 0;'><strong>Địa chỉ nhận hàng:</strong> {{shipping_address}}</p>" +
                "</div>" +
                "<p>Kỹ thuật viên của chúng tôi sẽ liên hệ xác nhận trước khi xuất kho bàn giao thiết bị.</p>"
        ));
        newOrder.setUpdatedAt(LocalDateTime.now());
        templateRepository.save(newOrder);

        EmailTemplateEntity newShipment = new EmailTemplateEntity();
        newShipment.setTemplateCode("NEW_SHIPMENT");
        newShipment.setTemplateName("New Shipment Notification (Thông báo xuất kho & Vận đơn)");
        newShipment.setSubject("Đơn hàng #VPA-{{order_code}} đã được xuất kho - VPA Sound");
        newShipment.setVariablesHint("{{customer_name}}, {{order_code}}, {{shipment_code}}, {{carrier_name}}, {{tracking_number}}");
        newShipment.setContentHtml(buildBaseLayout(
                "THÔNG BÁO XUẤT KHO & GIAO HÀNG",
                "<p>Xin chào <strong>{{customer_name}}</strong>,</p>" +
                "<p>Thiết bị thuộc đơn hàng <strong>#VPA-{{order_code}}</strong> đã được kiểm tra kỹ thuật, đóng gói tiêu chuẩn và bàn giao cho đơn vị vận chuyển.</p>" +
                "<div style='background:#f8f9fa;border-left:4px solid #111827;padding:14px;margin:16px 0;'>" +
                "<p style='margin:4px 0;'><strong>Phiếu xuất kho:</strong> {{shipment_code}}</p>" +
                "<p style='margin:4px 0;'><strong>Đơn vị vận chuyển:</strong> {{carrier_name}}</p>" +
                "<p style='margin:4px 0;'><strong>Mã vận đơn / Nhà xe:</strong> <span style='color:#2563eb;font-weight:bold;'>{{tracking_number}}</span></p>" +
                "</div>" +
                "<p>Quý khách vui lòng giữ liên lạc điện thoại để nhận hàng và kiểm tra ngoại quan kiện hàng cùng nhân viên giao nhận.</p>"
        ));
        newShipment.setUpdatedAt(LocalDateTime.now());
        templateRepository.save(newShipment);

        EmailTemplateEntity newInvoice = new EmailTemplateEntity();
        newInvoice.setTemplateCode("NEW_INVOICE");
        newInvoice.setTemplateName("Invoice Payment Confirmation (Xác nhận thanh toán hóa đơn)");
        newInvoice.setSubject("Hóa đơn thanh toán {{invoice_code}} cho đơn hàng #VPA-{{order_code}}");
        newInvoice.setVariablesHint("{{customer_name}}, {{order_code}}, {{invoice_code}}, {{grand_total}}");
        newInvoice.setContentHtml(buildBaseLayout(
                "XÁC NHẬN THANH TOÁN HÓA ĐƠN",
                "<p>Xin chào <strong>{{customer_name}}</strong>,</p>" +
                "<p>VPA Sound & Lighting xác nhận đã nhận đủ khoản thanh toán cho đơn hàng <strong>#VPA-{{order_code}}</strong>.</p>" +
                "<div style='background:#eff5ea;border-left:4px solid #16a34a;padding:14px;margin:16px 0;'>" +
                "<p style='margin:4px 0;'><strong>Số hóa đơn:</strong> {{invoice_code}}</p>" +
                "<p style='margin:4px 0;'><strong>Số tiền đã thanh toán:</strong> <strong>{{grand_total}}</strong></p>" +
                "<p style='margin:4px 0;'><strong>Trạng thái:</strong> ĐÃ THANH TOÁN (PAID)</p>" +
                "</div>" +
                "<p>Thiết bị được kích hoạt bảo hành chính hãng theo số Serial & hóa đơn điện tử của hệ thống.</p>"
        ));
        newInvoice.setUpdatedAt(LocalDateTime.now());
        templateRepository.save(newInvoice);
    }

    private String buildBaseLayout(String heading, String bodyHtml) {
        return "<div style='font-family:Arial,sans-serif;background:#f3f4f6;padding:24px;color:#1f2937;'>" +
               "<div style='max-width:620px;margin:0 auto;background:#ffffff;border:1px solid #d1d5db;'>" +
               "<div style='background:#0f172a;color:#ffffff;padding:20px 24px;border-bottom:4px solid #dc2626;'>" +
               "<span style='background:#dc2626;color:#ffffff;font-weight:900;padding:3px 8px;letter-spacing:1px;margin-right:8px;'>VPA</span>" +
               "<strong style='font-size:16px;letter-spacing:0.5px;'>VPA SOUND & LIGHTING</strong>" +
               "</div>" +
               "<div style='padding:24px;font-size:14px;line-height:1.6;'>" +
               "<h2 style='margin-top:0;font-size:18px;color:#111827;text-transform:uppercase;'>" + heading + "</h2>" +
               bodyHtml +
               "</div>" +
               "<div style='background:#f9fafb;border-top:1px solid #e5e7eb;padding:16px 24px;font-size:12px;color:#6b7280;'>" +
               "<strong>VPA Sound & Lighting</strong> — Thôn Nhân Quang, Xã Nam Trạch, Tỉnh Quảng Trị<br>" +
               "Hotline Kỹ Thuật & Báo Giá: <strong>0901 139 401</strong> • Website: vpasound.com" +
               "</div></div></div>";
    }
}
