package vpasound.com.core.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.dto.fontend.ResponseCartItem;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.ProductRepository;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartRestController {

    private final ProductRepository productRepository;
    private static final String CART_SESSION_KEY = "VPA_CART";

    @SuppressWarnings("unchecked")
    private Map<Long, ResponseCartItem> getCartMap(HttpSession session) {
        Map<Long, ResponseCartItem> cart = (Map<Long, ResponseCartItem>) session.getAttribute(CART_SESSION_KEY);
        if (cart == null) {
            cart = new LinkedHashMap<>();
            session.setAttribute(CART_SESSION_KEY, cart);
        }
        return cart;
    }

    // 1. API Thêm vào giỏ hàng
    @PostMapping("/add")
    public ResponseEntity<Map<String, Object>> addToCart(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "1") int qty,
            HttpSession session
    ) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm ID: " + productId));

        Map<Long, ResponseCartItem> cart = getCartMap(session);
        ResponseCartItem item = cart.get(productId);

        if (item == null) {
            item = new ResponseCartItem(
                    product.getId(),
                    product.getName(),
                    product.getSlug(),
                    product.getUrlImage(),
                    product.getPrice(),
                    qty
            );
            cart.put(productId, item);
        } else {
            item.setQty(item.getQty() + qty);
        }

        return ResponseEntity.ok(buildCartResponse(cart));
    }

    // 2. API Xóa 1 sản phẩm khỏi giỏ
    @PostMapping("/remove")
    public ResponseEntity<Map<String, Object>> removeFromCart(
            @RequestParam Long productId,
            HttpSession session
    ) {
        Map<Long, ResponseCartItem> cart = getCartMap(session);
        cart.remove(productId);
        return ResponseEntity.ok(buildCartResponse(cart));
    }

    // 3. API Lấy trạng thái giỏ hàng hiện tại
    @GetMapping
    public ResponseEntity<Map<String, Object>> getCart(HttpSession session) {
        return ResponseEntity.ok(buildCartResponse(getCartMap(session)));
    }
    
 // 4. API Cập nhật tăng/giảm số lượng trong Popup
    @PostMapping("/update")
    public ResponseEntity<Map<String, Object>> updateCartQty(
            @RequestParam Long productId,
            @RequestParam int qty,
            HttpSession session
    ) {
        Map<Long, ResponseCartItem> cart = getCartMap(session);
        ResponseCartItem item = cart.get(productId);

        if (item != null) {
            if (qty <= 0) {
                cart.remove(productId); // Tự động xóa nếu giảm về 0
            } else {
                item.setQty(qty);
            }
        }

        return ResponseEntity.ok(buildCartResponse(cart));
    }

    private Map<String, Object> buildCartResponse(Map<Long, ResponseCartItem> cart) {
        List<ResponseCartItem> items = new ArrayList<>(cart.values());
        int totalQuantity = items.stream().mapToInt(ResponseCartItem::getQty).sum();
        long totalAmount = items.stream().mapToLong(ResponseCartItem::getSubTotal).sum();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("items", items);
        res.put("totalQuantity", totalQuantity);
        res.put("totalAmount", totalAmount);
        return res;
    }
}