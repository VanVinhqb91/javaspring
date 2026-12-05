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
import vpasound.com.core.entity.OrderItemEntity;
import vpasound.com.core.entity.OrderShipmentEntity;
import vpasound.com.core.entity.OrderStatusHistoryEntity;
import vpasound.com.core.repository.OrderItemRepository;
import vpasound.com.core.repository.OrderRepository;
import vpasound.com.core.repository.OrderShipmentRepository;
import vpasound.com.core.repository.OrderStatusHistoryRepository;
import vpasound.com.core.repository.ProductRepository;

@Controller
@RequestMapping("/backend/sales/shipment")
@RequiredArgsConstructor
public class ShipmentController {

    private final OrderShipmentRepository shipmentRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Danh sách tất cả Phiếu xuất kho (Menu Sales -> Shipments)
    @GetMapping("")
    public String listShipments(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<OrderShipmentEntity> shipmentPage = shipmentRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, 15));
        model.addAttribute("shipmentPage", shipmentPage);
        model.addAttribute("shipments", shipmentPage.getContent());
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/sales/shipment/list";
    }

    // 2. Tạo Phiếu xuất kho & Trừ tồn kho
    @PostMapping("/create/{orderId}")
    @Transactional
    public String createShipment(
            @PathVariable @NonNull Long orderId,
            @RequestParam String carrierName,
            @RequestParam(required = false) String trackingNumber,
            @RequestParam(required = false) String shipmentNote,
            @RequestParam(defaultValue = "true") boolean deductStock,
            RedirectAttributes redirectAttributes
    ) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + orderId));

        List<OrderItemEntity> items = orderItemRepository.findAllByOrderId(order.getId().intValue());
        int totalQty = items.stream().mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 0).sum();

        OrderShipmentEntity shipment = new OrderShipmentEntity();
        shipment.setShipmentCode("TEMP-" + System.currentTimeMillis());
        shipment.setOrderId(order.getId());
        shipment.setOrderCode(order.getOrderCode());
        shipment.setShipToName(order.getReceiverName());
        shipment.setCarrierName(carrierName.trim());
        shipment.setTrackingNumber(trackingNumber != null ? trackingNumber.trim() : "");
        shipment.setTotalQty(totalQty);
        shipment.setNote(shipmentNote != null ? shipmentNote.trim() : "");
        shipment.setStatus("Shipped");
        shipment.setCreatedAt(LocalDateTime.now());

        OrderShipmentEntity savedShipment = shipmentRepository.save(shipment);
        String formattedCode = String.format("SHP-%06d", savedShipment.getId());
        savedShipment.setShipmentCode(formattedCode);
        shipmentRepository.save(savedShipment);

        if (deductStock) {
            for (OrderItemEntity item : items) {
                if (item.getProductId() != null && item.getQuantity() != null) {
                    productRepository.findById(item.getProductId().longValue()).ifPresent(prod -> {
                        int currentQty = prod.getQty() != null ? prod.getQty() : 0;
                        int currentSold = prod.getQtySold() != null ? prod.getQtySold() : 0;
                        prod.setQty(Math.max(0, currentQty - item.getQuantity()));
                        prod.setQtySold(currentSold + item.getQuantity());
                        productRepository.save(prod);
                    });
                }
            }
        }

        if (!"COMPLETE".equalsIgnoreCase(order.getStatus()) && !"CLOSED".equalsIgnoreCase(order.getStatus())) {
            order.setStatus("SHIPPING");
            order.setUpdatedAt(new Date());
            orderRepository.save(order);
        }

        OrderStatusHistoryEntity history = new OrderStatusHistoryEntity();
        history.setOrderId(order.getId());
        history.setStatus(order.getStatus());
        String trackingInfo = (trackingNumber != null && !trackingNumber.isBlank()) ? " - Mã vận đơn: " + trackingNumber.trim() : "";
        history.setComment("Đã tạo phiếu xuất kho " + formattedCode + " qua " + carrierName.trim() + trackingInfo);
        history.setIsCustomerNotified(true);
        history.setIsVisibleOnFront(true);
        history.setCreatedBy("Admin VPA Sound");
        history.setCreatedAt(LocalDateTime.now());
        historyRepository.save(history);

        redirectAttributes.addFlashAttribute("successMessage", "Đã xuất kho " + formattedCode + " và cập nhật trạng thái giao hàng!");
        return "redirect:" + secretUrlKeyAdmin.url("/backend/sales/order/view/" + orderId);
    }

    // 3. Xem & In Phiếu xuất kho
    @GetMapping("/view/{id}")
    public String viewShipment(@PathVariable Long id, Model model) {
        OrderShipmentEntity shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phiếu xuất kho ID: " + id));
        OrderEntity order = orderRepository.findById(shipment.getOrderId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng!"));
        List<OrderItemEntity> orderItems = orderItemRepository.findAllByOrderId(order.getId().intValue());

        model.addAttribute("shipment", shipment);
        model.addAttribute("order", order);
        model.addAttribute("orderItems", orderItems);
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/sales/shipment/view";
    }
}
