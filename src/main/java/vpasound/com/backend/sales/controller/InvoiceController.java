package vpasound.com.backend.sales.controller;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.OrderEntity;
import vpasound.com.core.entity.OrderInvoiceEntity;
import vpasound.com.core.entity.OrderItemEntity;
import vpasound.com.core.entity.OrderStatusHistoryEntity;
import vpasound.com.core.repository.OrderInvoiceRepository;
import vpasound.com.core.repository.OrderItemRepository;
import vpasound.com.core.repository.OrderRepository;
import vpasound.com.core.repository.OrderStatusHistoryRepository;

@Controller
@RequestMapping("/backend/sales/invoice")
@RequiredArgsConstructor
public class InvoiceController {

    private final OrderInvoiceRepository invoiceRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách tất cả Hóa đơn (Menu Sales -> Invoices)
    @GetMapping("")
    public String listInvoices(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<OrderInvoiceEntity> invoicePage = invoiceRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, 15));
        model.addAttribute("invoicePage", invoicePage);
        model.addAttribute("invoices", invoicePage.getContent());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/sales/invoice/list";
    }

    // 2. Tạo Hóa đơn từ Đơn hàng
    @PostMapping("/create/{orderId}")
    @Transactional
    public String createInvoice(@PathVariable @NonNull Long orderId, RedirectAttributes redirectAttributes) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + orderId));

        OrderInvoiceEntity invoice = new OrderInvoiceEntity();
        invoice.setInvoiceCode("TEMP-" + System.currentTimeMillis());
        invoice.setOrderId(order.getId());
        invoice.setOrderCode(order.getOrderCode());
        invoice.setBillToName(order.getReceiverName());
        invoice.setGrandTotal(order.getFinalPrice() != null ? order.getFinalPrice() : 0.0);
        invoice.setStatus("Paid");
        invoice.setCreatedAt(LocalDateTime.now());

        OrderInvoiceEntity savedInvoice = invoiceRepository.save(invoice);
        String formattedCode = String.format("INV-%06d", savedInvoice.getId());
        savedInvoice.setInvoiceCode(formattedCode);
        invoiceRepository.save(savedInvoice);

        order.setPaymentStatus(1);
        if ("PENDING".equalsIgnoreCase(order.getStatus())) {
            order.setStatus("PROCESSING");
        }
        order.setUpdatedAt(new Date());
        orderRepository.save(order);

        OrderStatusHistoryEntity history = new OrderStatusHistoryEntity();
        history.setOrderId(order.getId());
        history.setStatus(order.getStatus());
        history.setComment("Đã xuất hóa đơn thanh toán " + formattedCode + " (Trạng thái: Paid)");
        history.setIsCustomerNotified(true);
        history.setIsVisibleOnFront(true);
        history.setCreatedBy("Admin VPA Sound");
        history.setCreatedAt(LocalDateTime.now());
        historyRepository.save(history);

        redirectAttributes.addFlashAttribute("successMessage", "Đã xuất hóa đơn " + formattedCode + " thành công!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + orderId);
    }

    // 3. Xem & In chi tiết Hóa đơn
    @GetMapping("/view/{id}")
    public String viewInvoice(@PathVariable Long id, Model model) {
        OrderInvoiceEntity invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hóa đơn ID: " + id));
        OrderEntity order = orderRepository.findById(invoice.getOrderId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng!"));
        List<OrderItemEntity> orderItems = orderItemRepository.findAllByOrderId(order.getId().intValue());

        model.addAttribute("invoice", invoice);
        model.addAttribute("order", order);
        model.addAttribute("orderItems", orderItems);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/sales/invoice/view";
    }
}
