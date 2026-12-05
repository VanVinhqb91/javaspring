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
import vpasound.com.core.entity.OrderCreditMemoEntity;
import vpasound.com.core.entity.OrderEntity;
import vpasound.com.core.entity.OrderItemEntity;
import vpasound.com.core.entity.OrderStatusHistoryEntity;
import vpasound.com.core.repository.OrderCreditMemoRepository;
import vpasound.com.core.repository.OrderItemRepository;
import vpasound.com.core.repository.OrderRepository;
import vpasound.com.core.repository.OrderStatusHistoryRepository;
import vpasound.com.core.repository.ProductRepository;

@Controller
@RequestMapping("/backend/sales/credit-memo")
@RequiredArgsConstructor
public class CreditMemoController {

    private final OrderCreditMemoRepository creditMemoRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách tất cả Phiếu hoàn tiền (Menu Sales -> Credit Memos)
    @GetMapping("")
    public String listCreditMemos(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<OrderCreditMemoEntity> cmPage = creditMemoRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, 15));
        model.addAttribute("cmPage", cmPage);
        model.addAttribute("creditMemos", cmPage.getContent());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/sales/credit_memo/list";
    }

    // 2. Tạo Phiếu hoàn tiền & Hoàn tồn kho
    @PostMapping("/create/{orderId}")
    @Transactional
    public String createCreditMemo(
            @PathVariable @NonNull Long orderId,
            @RequestParam Double refundAmount,
            @RequestParam(required = false) String reason,
            @RequestParam(defaultValue = "false") boolean returnToStock,
            RedirectAttributes redirectAttributes
    ) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + orderId));

        OrderCreditMemoEntity cm = new OrderCreditMemoEntity();
        cm.setCreditMemoCode("TEMP-" + System.currentTimeMillis());
        cm.setOrderId(order.getId());
        cm.setOrderCode(order.getOrderCode());
        cm.setBillToName(order.getReceiverName());
        cm.setRefundAmount(refundAmount);
        cm.setReason(reason != null ? reason.trim() : "");
        cm.setReturnToStock(returnToStock);
        cm.setStatus("Refunded");
        cm.setCreatedAt(LocalDateTime.now());

        OrderCreditMemoEntity savedCm = creditMemoRepository.save(cm);
        String formattedCode = String.format("CM-%06d", savedCm.getId());
        savedCm.setCreditMemoCode(formattedCode);
        creditMemoRepository.save(savedCm);

        if (returnToStock) {
            List<OrderItemEntity> items = orderItemRepository.findAllByOrderId(order.getId().intValue());
            for (OrderItemEntity item : items) {
                if (item.getProductId() != null && item.getQuantity() != null) {
                    productRepository.findById(item.getProductId().longValue()).ifPresent(prod -> {
                        int currentQty = prod.getQty() != null ? prod.getQty() : 0;
                        prod.setQty(currentQty + item.getQuantity());
                        productRepository.save(prod);
                    });
                }
            }
        }

        double totalRefunded = creditMemoRepository.findAllByOrderIdOrderByCreatedAtDesc(order.getId())
                .stream().mapToDouble(c -> c.getRefundAmount() != null ? c.getRefundAmount() : 0.0).sum();
        double grandTotal = order.getFinalPrice() != null ? order.getFinalPrice() : 0.0;

        if (totalRefunded >= grandTotal) {
            order.setStatus("CLOSED");
            order.setUpdatedAt(new Date());
            orderRepository.save(order);
        }

        OrderStatusHistoryEntity history = new OrderStatusHistoryEntity();
        history.setOrderId(order.getId());
        history.setStatus(order.getStatus());
        history.setComment("Đã tạo phiếu hoàn tiền " + formattedCode + " số tiền " + String.format("%,.0f", refundAmount) + " đ"
                + (reason != null && !reason.isBlank() ? " (Lý do: " + reason.trim() + ")" : ""));
        history.setIsCustomerNotified(true);
        history.setIsVisibleOnFront(true);
        history.setCreatedBy("Admin VPA Sound");
        history.setCreatedAt(LocalDateTime.now());
        historyRepository.save(history);

        redirectAttributes.addFlashAttribute("successMessage", "Đã tạo phiếu hoàn tiền " + formattedCode + " thành công!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + orderId);
    }

    // 3. Xem & In Phiếu hoàn tiền
    @GetMapping("/view/{id}")
    public String viewCreditMemo(@PathVariable Long id, Model model) {
        OrderCreditMemoEntity creditMemo = creditMemoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu hoàn tiền ID: " + id));
        OrderEntity order = orderRepository.findById(creditMemo.getOrderId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng!"));
        List<OrderItemEntity> orderItems = orderItemRepository.findAllByOrderId(order.getId().intValue());

        model.addAttribute("creditMemo", creditMemo);
        model.addAttribute("order", order);
        model.addAttribute("orderItems", orderItems);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/sales/credit_memo/view";
    }
}
