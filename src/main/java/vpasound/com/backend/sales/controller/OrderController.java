package vpasound.com.backend.sales.controller;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import vpasound.com.backend.sales.service.OrderService;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.dto.fontend.ResponseCartItem;
import vpasound.com.core.dto.request.backend.UpdateOrderTotalBlockDto;
import vpasound.com.core.entity.*;
import vpasound.com.core.repository.*;

@Controller
@RequestMapping("/backend/sales/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OrderInvoiceRepository invoiceRepository;
    private final OrderCreditMemoRepository creditMemoRepository;
    private final OrderShipmentRepository shipmentRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách đơn hàng (Lọc trạng thái, tìm kiếm & phân trang)
    @GetMapping("")
    public String getOrder(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            Model model
    ) {
        Pageable pageable = PageRequest.of(page, size);
        String cleanKeyword = (keyword != null) ? keyword.trim().replace("#VPA-", "").replace("#", "") : "";
        Page<OrderEntity> orderPage = orderRepository.searchOrders(status, cleanKeyword, pageable);

        model.addAttribute("orderPage", orderPage);
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("currentStatus", status != null ? status : "");
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);

        return "backend/sales/order/list";
    }

    // 2. Xem chi tiết đơn hàng (Đổ dữ liệu cho cả 5 tab)
    @GetMapping("/view/{id}")
    public String viewOrder(@PathVariable @NonNull Long id, Model model) {
        Optional<OrderEntity> orderEntity = orderService.findOrderById(id);
        if (orderEntity.isPresent()) {
            OrderEntity order = orderEntity.get();
            List<OrderItemEntity> orderItems = orderItemRepository.findAllByOrderId(order.getId().intValue());
            List<OrderStatusHistoryEntity> histories = historyRepository.findAllByOrderIdOrderByCreatedAtDesc(order.getId());
            List<OrderInvoiceEntity> invoices = invoiceRepository.findAllByOrderIdOrderByCreatedAtDesc(order.getId());
            List<OrderCreditMemoEntity> creditMemos = creditMemoRepository.findAllByOrderIdOrderByCreatedAtDesc(order.getId());
            List<OrderShipmentEntity> shipments = shipmentRepository.findAllByOrderIdOrderByCreatedAtDesc(order.getId());

            double totalRefunded = creditMemos.stream()
                    .mapToDouble(cm -> cm.getRefundAmount() != null ? cm.getRefundAmount() : 0.0)
                    .sum();

            model.addAttribute("order", order);
            model.addAttribute("orderItems", orderItems);
            model.addAttribute("histories", histories);
            model.addAttribute("invoices", invoices);
            model.addAttribute("creditMemos", creditMemos);
            model.addAttribute("shipments", shipments);
            model.addAttribute("totalRefunded", totalRefunded);
        }
        model.addAttribute("orderId", id);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);

        return "backend/sales/order/view";
    }

    // 3. Cập nhật Trạng thái, Thanh toán, Phí ship, Giảm giá & Ghi chú
    @PostMapping("/view/{id}")
    @Transactional
    public String updateOrderTotalBlock(
            @PathVariable @NonNull Long id,
            @RequestParam(name = "status") String status,
            @RequestParam(name = "paymentStatus", required = false) Integer paymentStatus,
            @RequestParam(name = "shippingFee", defaultValue = "0") Integer shippingFee,
            @RequestParam(name = "discountAmount", defaultValue = "0") Integer discountAmount,
            @RequestParam(name = "note", required = false) String note,
            @RequestParam(name = "notifyCustomer", defaultValue = "false") boolean notifyCustomer,
            @RequestParam(name = "visibleOnStorefront", defaultValue = "false") boolean visibleOnStorefront,
            RedirectAttributes redirectAttributes
    ) {
        try {
            UpdateOrderTotalBlockDto orderTotalBlockDto = new UpdateOrderTotalBlockDto();
            orderTotalBlockDto.setStatus(status);
            orderTotalBlockDto.setNote(note);
            orderService.updateTotalBlock(id, orderTotalBlockDto);

            orderService.findOrderById(id).ifPresent(order -> {
                if (paymentStatus != null) {
                    order.setPaymentStatus(paymentStatus);
                }
                order.setShippingFee(shippingFee);
                order.setDiscountAmount(discountAmount);

                int baseTotal = order.getTotalPrice() != null ? order.getTotalPrice() : 0;
                double finalPrice = Math.max(0, baseTotal + shippingFee - discountAmount);
                order.setFinalPrice(finalPrice);
                order.setUpdatedAt(new Date());
                orderRepository.save(order);

                saveHistory(order.getId(), status, note != null ? note.trim() : "", notifyCustomer, visibleOnStorefront);
            });

            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thông tin đơn hàng thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi cập nhật đơn hàng: " + e.getMessage());
        }

        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + id);
    }

    // 4. Nút HOLD / UNHOLD (Tạm giữ / Mở khóa đơn hàng)
    @PostMapping("/hold/{id}")
    @Transactional
    public String toggleHoldOrder(@PathVariable @NonNull Long id, RedirectAttributes redirectAttributes) {
        OrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + id));

        boolean isOnHold = "ON_HOLD".equalsIgnoreCase(order.getStatus());
        String newStatus = isOnHold ? "PENDING" : "ON_HOLD";
        String msg = isOnHold
                ? "Admin đã mở khóa đơn hàng (Unhold) -> Chuyển về PENDING"
                : "Admin đã tạm giữ đơn hàng (Hold) -> Chờ xác minh / chờ hàng về kho";

        order.setStatus(newStatus);
        order.setUpdatedAt(new Date());
        orderRepository.save(order);

        saveHistory(order.getId(), newStatus, msg, false, false);
        redirectAttributes.addFlashAttribute("successMessage", msg);
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + id);
    }

    // 5. Nút REORDER (Tạo đơn hàng mới giống hệt đơn cũ)
    @PostMapping("/reorder/{id}")
    @Transactional
    public String reorder(@PathVariable @NonNull Long id, RedirectAttributes redirectAttributes) {
        OrderEntity oldOrder = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + id));

        OrderEntity newOrder = new OrderEntity();
        newOrder.setUserId(oldOrder.getUserId());
        newOrder.setReceiverName(oldOrder.getReceiverName());
        newOrder.setReceiverPhone(oldOrder.getReceiverPhone());
        newOrder.setReceiverEmail(oldOrder.getReceiverEmail());
        newOrder.setShippingAddress(oldOrder.getShippingAddress());
        newOrder.setBillingAddress(oldOrder.getBillingAddress());
        newOrder.setTotalPrice(oldOrder.getTotalPrice());
        newOrder.setShippingFee(oldOrder.getShippingFee());
        newOrder.setDiscountAmount(oldOrder.getDiscountAmount());
        newOrder.setFinalPrice(oldOrder.getFinalPrice());
        newOrder.setPaymentMethod(oldOrder.getPaymentMethod());
        newOrder.setPaymentStatus(0);
        newOrder.setStatus("PENDING");
        newOrder.setNote("Đặt lại (Reorder) từ đơn hàng #VPA-" + oldOrder.getOrderCode());
        newOrder.setCreatedAt(new Date());
        newOrder.setUpdatedAt(new Date());

        OrderEntity savedNewOrder = orderRepository.save(newOrder);
        Integer newOrderCode = 100000 + savedNewOrder.getId().intValue();
        savedNewOrder.setOrderCode(newOrderCode);
        orderRepository.save(savedNewOrder);

        List<OrderItemEntity> oldItems = orderItemRepository.findAllByOrderId(oldOrder.getId().intValue());
        for (OrderItemEntity oldItem : oldItems) {
            OrderItemEntity newItem = new OrderItemEntity();
            newItem.setOrderId(savedNewOrder.getId().intValue());
            newItem.setProductId(oldItem.getProductId());
            newItem.setProductSku(oldItem.getProductSku());
            newItem.setComboId(oldItem.getComboId());
            newItem.setQuantity(oldItem.getQuantity());
            newItem.setPrice(oldItem.getPrice());
            newItem.setSubtotal(oldItem.getSubtotal());
            orderItemRepository.save(newItem);
        }

        saveHistory(savedNewOrder.getId(), "PENDING", "Tạo đơn hàng mới (Reorder) từ đơn gốc #VPA-" + oldOrder.getOrderCode(), false, false);
        redirectAttributes.addFlashAttribute("successMessage", "Đã tạo đơn hàng đặt lại #VPA-" + newOrderCode + " thành công!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + savedNewOrder.getId());
    }

    // 6. Nút SEND EMAIL (Gửi lại thông báo xác nhận đơn hàng)
//    @PostMapping("/email/{id}")
//    @Transactional
//    public String sendOrderEmail(@PathVariable @NonNull Long id, RedirectAttributes redirectAttributes) {
//        OrderEntity order = orderRepository.findById(id)
//                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + id));
//
//        String emailTarget = (order.getReceiverEmail() != null && !order.getReceiverEmail().isBlank())
//                ? order.getReceiverEmail()
//                : "khách hàng (chưa có email)";
//
//        saveHistory(order.getId(), order.getStatus(), "Đã gửi lại thông báo xác nhận đơn hàng tới: " + emailTarget, true, false);
//        redirectAttributes.addFlashAttribute("successMessage", "Đã gửi thông báo xác nhận đơn hàng tới " + emailTarget);
//        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + id);
//    }

    // 7. Nút EDIT CUSTOMER (Cập nhật thông tin khách hàng trong đơn)
    @PostMapping("/update-customer/{id}")
    @Transactional
    public String updateOrderCustomer(
            @PathVariable @NonNull Long id,
            @RequestParam String receiverName,
            @RequestParam String receiverPhone,
            @RequestParam(required = false) String receiverEmail,
            RedirectAttributes redirectAttributes
    ) {
        OrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + id));

        String oldInfo = order.getReceiverName() + " - " + order.getReceiverPhone();
        order.setReceiverName(receiverName.trim());
        order.setReceiverPhone(receiverPhone.trim());
        order.setReceiverEmail(receiverEmail != null ? receiverEmail.trim() : "");
        order.setUpdatedAt(new Date());
        orderRepository.save(order);

        saveHistory(order.getId(), order.getStatus(),
                "Admin đã cập nhật thông tin khách hàng từ [" + oldInfo + "] sang [" + order.getReceiverName() + " - " + order.getReceiverPhone() + "]",
                false, false);

        redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật thông tin khách hàng thành công!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + id);
    }

    // 8. Nút LOGIN AS CUSTOMER (Nạp giỏ hàng & mở trang Thanh toán đặt hộ khách)
    @GetMapping("/login-as-customer/{id}")
    public String loginAsCustomer(@PathVariable @NonNull Long id, HttpSession session) {
        OrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + id));

        List<OrderItemEntity> items = orderItemRepository.findAllByOrderId(order.getId().intValue());
        Map<Long, ResponseCartItem> cart = new LinkedHashMap<>();

        for (OrderItemEntity item : items) {
            if (item.getProduct() != null) {
                ResponseCartItem cartItem = new ResponseCartItem(
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getProduct().getSlug(),
                        item.getProduct().getUrlImage(),
                        item.getPrice(),
                        item.getQuantity()
                );
                cart.put(item.getProduct().getId(), cartItem);
            }
        }

        session.setAttribute("VPA_CART", cart);
        session.setAttribute("IMPERSONATE_ORDER", order);
        return "redirect:/thanh-toan";
    }

    // Hàm dùng chung ghi nhật ký vào bảng vha_order_status_history
    private void saveHistory(Long orderId, String status, String comment, boolean notified, boolean visible) {
        OrderStatusHistoryEntity history = new OrderStatusHistoryEntity();
        history.setOrderId(orderId);
        history.setStatus(status);
        history.setComment(comment);
        history.setIsCustomerNotified(notified);
        history.setIsVisibleOnFront(visible);
        history.setCreatedBy("Admin VPA Sound");
        history.setCreatedAt(LocalDateTime.now());
        historyRepository.save(history);
    }
}
