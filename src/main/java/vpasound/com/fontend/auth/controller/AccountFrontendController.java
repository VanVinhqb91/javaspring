package vpasound.com.fontend.auth.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.OrderEntity;
import vpasound.com.core.entity.OrderItemEntity;
import vpasound.com.core.entity.UserEntity;
import vpasound.com.core.helper.AddressSnapshot;
import vpasound.com.core.repository.OrderRepository;
import vpasound.com.core.repository.UserRepository;

@Controller
@RequestMapping("/tai-khoan")
@RequiredArgsConstructor
public class AccountFrontendController {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    // 1. Trang Hồ sơ cá nhân & Đổi mật khẩu (/tai-khoan)
    @GetMapping("")
    public String profilePage(HttpSession session, Model model) {
        UserEntity sessionUser = (UserEntity) session.getAttribute("user");
        if (sessionUser == null) {
            return "redirect:/";
        }

        // Lấy bản ghi mới nhất từ DB
        UserEntity user = userRepository.findById(sessionUser.getId()).orElse(sessionUser);
        session.setAttribute("user", user);

        model.addAttribute("user", user);
        model.addAttribute("activeTab", "profile");
        return "fontend/account/profile";
    }

    // 2. Cập nhật thông tin cá nhân
    @PostMapping("/update-profile")
    public String updateProfile(
            @RequestParam String fullName,
            @RequestParam(required = false) String phone,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        UserEntity sessionUser = (UserEntity) session.getAttribute("user");
        if (sessionUser == null) return "redirect:/";

        UserEntity user = userRepository.findById(sessionUser.getId()).orElseThrow();
        user.setUsername(fullName.trim());
        if (phone != null) user.setPhone(phone.trim());

        UserEntity updated = userRepository.save(user);
        session.setAttribute("user", updated);

        redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật thông tin tài khoản thành công!");
        return "redirect:/tai-khoan";
    }

    // Cập nhật Địa chỉ giao nhận dạng JSON AddressSnapshot từ Popup Modal
    @PostMapping("/update-address")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> updateAddressJson(
            @RequestBody AddressSnapshot addressSnapshot,
            HttpSession session
    ) {
        try {
            UserEntity sessionUser = (UserEntity) session.getAttribute("user");
            if (sessionUser == null) {
                return ResponseEntity.status(401).body(Map.of("message", "Phiên đăng nhập hết hạn, vui lòng đăng nhập lại!"));
            }

            UserEntity user = userRepository.findById(sessionUser.getId())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy tài khoản!"));
            
            user.setAddress(addressSnapshot);
            UserEntity updated = userRepository.saveAndFlush(user);
            session.setAttribute("user", updated);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "fullAddress", addressSnapshot.getFullAddress()
            ));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", "Lỗi Server: " + e.getMessage()));
        }
    }



    // 3. Đổi mật khẩu
    @PostMapping("/change-password")
    public String changePassword(
            @RequestParam String currentPassword,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        UserEntity sessionUser = (UserEntity) session.getAttribute("user");
        if (sessionUser == null) return "redirect:/";

        UserEntity user = userRepository.findById(sessionUser.getId()).orElseThrow();

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mật khẩu hiện tại không chính xác!");
            return "redirect:/tai-khoan";
        }

        if (newPassword == null || newPassword.length() < 6) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mật khẩu mới phải có ít nhất 6 ký tự!");
            return "redirect:/tai-khoan";
        }

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Xác nhận mật khẩu mới không khớp!");
            return "redirect:/tai-khoan";
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        redirectAttributes.addFlashAttribute("successMessage", "Đổi mật khẩu thành công!");
        return "redirect:/tai-khoan";
    }

    // 4. Trang Lịch sử đơn hàng của tôi (/tai-khoan/don-hang)
    @GetMapping("/don-hang")
    public String orderHistoryPage(HttpSession session, Model model) {
        UserEntity sessionUser = (UserEntity) session.getAttribute("user");
        if (sessionUser == null) {
            return "redirect:/";
        }

        UserEntity user = userRepository.findById(sessionUser.getId()).orElse(sessionUser);
        Integer uid = user.getId() != null ? user.getId().intValue() : null;
        List<OrderEntity> orders = orderRepository.findCustomerOrdersWithItems(uid, user.getEmail(), user.getPhone());

        model.addAttribute("user", user);
        model.addAttribute("orders", orders);
        model.addAttribute("activeTab", "orders");
        return "fontend/account/orders";
    }
}
