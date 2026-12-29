package vpasound.com.fontend.cart.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import vpasound.com.backend.sales.service.AddressService;
import vpasound.com.core.dto.fontend.ResponseCartItem;
import vpasound.com.core.entity.AddressDistrictEntity;
import vpasound.com.core.entity.AddressProvinceEntity;
import vpasound.com.core.entity.AddressWardEntity;
import vpasound.com.core.entity.OrderEntity;
import vpasound.com.core.entity.OrderItemEntity;
import vpasound.com.core.entity.UserEntity;
import vpasound.com.core.helper.AddressSnapshot;
import vpasound.com.core.helper.FormatPriceVnd;
import vpasound.com.core.repository.AddressDistrictRepository;
import vpasound.com.core.repository.AddressProvinceRepository;
import vpasound.com.core.repository.AddressWardRepository;
import vpasound.com.core.repository.OrderItemRepository;
import vpasound.com.core.repository.OrderRepository;
import vpasound.com.core.repository.ProductRepository;
import vpasound.com.core.repository.UserRepository;
import vpasound.com.fontend.home.service.TelegramSmsService;

@Controller
@RequiredArgsConstructor
public class CheckoutController {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final AddressService addressService;
    private final AddressProvinceRepository provinceRepository;
    private final AddressDistrictRepository districtRepository;
    private final AddressWardRepository wardRepository;
    private final TelegramSmsService telegramSmsService;
    private final UserRepository userRepository;
    private final FormatPriceVnd formatPriceVnd;

    private static final String CART_SESSION_KEY = "VPA_CART";

    @SuppressWarnings("unchecked")
    private Map<Long, ResponseCartItem> getCartMap(HttpSession session) {
        return (Map<Long, ResponseCartItem>) session.getAttribute(CART_SESSION_KEY);
    }

    // 1. Hiển thị trang Thanh toán (/thanh-toan)
    @GetMapping("/thanh-toaned")
    public String showCheckoutPaged(HttpSession session, Model model) {
        Map<Long, ResponseCartItem> cart = getCartMap(session);
        if (cart == null || cart.isEmpty()) {
            return "redirect:/danh-muc";
        }

        List<ResponseCartItem> items = new ArrayList<>(cart.values());
        int totalQuantity = items.stream().mapToInt(ResponseCartItem::getQty).sum();
        long totalAmount = items.stream().mapToLong(ResponseCartItem::getSubTotal).sum();

        model.addAttribute("cartItems", items);
        model.addAttribute("totalQuantity", totalQuantity);
        model.addAttribute("totalAmount", totalAmount);
        model.addAttribute("provinces", addressService.getAllProvinces());

        return "fontend/cart/checkout";
    }
    
 // 1. Hiển thị trang Thanh toán (/thanh-toan)
    @GetMapping("/thanh-toan")
    public String showCheckoutPage(HttpSession session, Model model) {
        Map<Long, ResponseCartItem> cart = getCartMap(session);
        if (cart == null || cart.isEmpty()) {
            return "redirect:/danh-muc";
        }

        List<ResponseCartItem> items = new ArrayList<>(cart.values());
        int totalQuantity = items.stream().mapToInt(ResponseCartItem::getQty).sum();
        long totalAmount = items.stream().mapToLong(ResponseCartItem::getSubTotal).sum();

        model.addAttribute("cartItems", items);
        model.addAttribute("totalQuantity", totalQuantity);
        model.addAttribute("totalAmount", totalAmount);
        model.addAttribute("provinces", addressService.getAllProvinces());

        // Lấy thông tin User & AddressSnapshot mới nhất từ DB nếu đã đăng nhập
        UserEntity sessionUser = (UserEntity) session.getAttribute("user");
        if (sessionUser != null) {
            UserEntity freshUser = userRepository.findById(sessionUser.getId()).orElse(sessionUser);
            session.setAttribute("user", freshUser);
            model.addAttribute("loggedUser", freshUser);

            // Nếu user đã lưu AddressSnapshot -> Nạp sẵn danh sách Quận/Huyện & Phường/Xã để chọn ngay trên HTML
            if (freshUser.getAddress() != null) {
                AddressSnapshot addr = freshUser.getAddress();
                model.addAttribute("savedAddr", addr);

                if (addr.getProvinceId() != null) {
                    model.addAttribute("districts", addressService.getDistrictsByProvince(addr.getProvinceId().longValue()));
                }
                if (addr.getDistrictId() != null) {
                    model.addAttribute("wards", addressService.getWardsByDistrict(addr.getDistrictId().longValue()));
                }
            }
        }

        return "fontend/cart/checkout";
    }


    // 2. Xử lý Submit Đặt hàng
    @PostMapping("/thanh-toan")
    @Transactional
    public String processCheckout(
            @RequestParam String receiverName,
            @RequestParam String customerPhone,
            @RequestParam(required = false) String customerEmail,
            @RequestParam Long provinceId,
            @RequestParam Long districtId,
            @RequestParam Long wardId,
            @RequestParam String detailAddress,
            @RequestParam(required = false) String note,
            @RequestParam(defaultValue = "1") Integer paymentMethod,
            HttpSession session
    ) {
        Map<Long, ResponseCartItem> cart = getCartMap(session);
        if (cart == null || cart.isEmpty()) {
            return "redirect:/danh-muc";
        }

        List<ResponseCartItem> items = new ArrayList<>(cart.values());
        int totalPrice = (int) items.stream().mapToLong(ResponseCartItem::getSubTotal).sum();

        // Tra cứu thông tin Tỉnh / Huyện / Xã từ Database
        AddressProvinceEntity province = provinceRepository.findById(provinceId).orElse(null);
        AddressDistrictEntity district = districtRepository.findById(districtId).orElse(null);
        AddressWardEntity ward = wardRepository.findById(wardId).orElse(null);

        String pName = province != null ? province.getName() : "";
        String dName = district != null ? district.getName() : "";
        String wName = ward != null ? ward.getName() : "";
        String cleanDetail = detailAddress.trim();

        // Ghép địa chỉ đầy đủ
        String fullAddr = String.join(", ",
                Stream.of(cleanDetail, wName, dName, pName)
                        .filter(s -> s != null && !s.isBlank())
                        .toList()
        );

        // Đóng gói AddressSnapshot (JSON)
        AddressSnapshot addressSnap = new AddressSnapshot();
        addressSnap.setProvinceId(provinceId.intValue());
        addressSnap.setDistrictId(districtId.intValue());
        addressSnap.setWardId(wardId.intValue());
        addressSnap.setProvinceName(pName);
        addressSnap.setDistrictName(dName);
        addressSnap.setWardName(wName);
        addressSnap.setDetailAddress(cleanDetail);
        addressSnap.setFullAddress(fullAddr);

        // Lưu đơn hàng chính vào bảng sale_orders
        OrderEntity order = new OrderEntity();
        order.setReceiverName(receiverName.trim());
        order.setReceiverPhone(customerPhone.trim());
        order.setReceiverEmail(customerEmail);
        order.setShippingAddress(addressSnap);
        order.setBillingAddress(addressSnap);
        order.setTotalPrice(totalPrice);
        order.setShippingFee(0);
        order.setDiscountAmount(0);
        order.setFinalPrice((double) totalPrice);
        order.setPaymentMethod(paymentMethod); // 1: COD, 2: Chuyển khoản
        order.setPaymentStatus(0);             // 0: Chưa thanh toán
        order.setStatus("pending");            // Chờ xác nhận
        order.setNote(note);
        order.setCreatedAt(new Date());
        order.setUpdatedAt(new Date());

        OrderEntity savedOrder = orderRepository.save(order);

        // Sinh mã đơn hàng duy nhất theo ID vừa lưu
        Integer orderCode = 100000 + savedOrder.getId().intValue();
        
        String orderOldString = "#" + orderCode.toString();
        String totalPriceString = formatPriceVnd.formatPrice(savedOrder.getFinalPrice());
        
        savedOrder.setOrderCode(orderCode);
        orderRepository.save(savedOrder);

        // Lưu danh sách từng sản phẩm vào bảng vha_order_items
        for (ResponseCartItem item : items) {
            OrderItemEntity orderItem = new OrderItemEntity();
            orderItem.setOrderId(savedOrder.getId().intValue());
            orderItem.setProductId(item.getProductId().intValue());

            productRepository.findById(item.getProductId()).ifPresent(p -> {
                orderItem.setProductSku(p.getSku());
            });

            orderItem.setQuantity(item.getQty());
            orderItem.setPrice(item.getPrice());
            orderItem.setSubtotal(item.getSubTotal());

            orderItemRepository.save(orderItem);
        }
        
        // Thông báo qua Telegram Bot khi có đơn hàng mới
        CompletableFuture.runAsync(() -> {
        	telegramSmsService.sendNotificationSms("Đơn hàng mới", orderOldString, totalPriceString);
        });
        
        // Xóa giỏ hàng khỏi Session sau khi đặt hàng thành công
        session.removeAttribute(CART_SESSION_KEY);
        
        return "redirect:/dat-hang-thanh-cong?code=" + orderCode;
    }

    // 3. Trang thông báo Đặt hàng thành công (/dat-hang-thanh-cong)
    @GetMapping("/dat-hang-thanh-cong")
    public String orderSuccess(@RequestParam Integer code, Model model) {
        OrderEntity order = orderRepository.findByOrderCode(code)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng: " + code));

        List<OrderItemEntity> orderItems = orderItemRepository.findAllByOrderId(order.getId().intValue());

        model.addAttribute("order", order);
        model.addAttribute("orderItems", orderItems);
        return "fontend/cart/checkout_success";
    }
}
