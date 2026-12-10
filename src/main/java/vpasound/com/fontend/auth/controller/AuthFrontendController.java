package vpasound.com.fontend.auth.controller;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.UserEntity;
import vpasound.com.core.repository.UserRepository;

@Controller
@RequiredArgsConstructor
public class AuthFrontendController {
	private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // 1. Đăng nhập AJAX (Dùng đúng findUserByEmail & passwordEncoder.matches)
    @PostMapping("/api/public/auth/login")
    @ResponseBody
    public ResponseEntity<?> login(@RequestBody Map<String, String> payload, HttpServletRequest request) {
        String email = payload.getOrDefault("email", "").trim().toLowerCase();
        String password = payload.getOrDefault("password", "");

        if (email.isEmpty() || password.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Vui lòng nhập đầy đủ Email và Mật khẩu!"));
        }

        Optional<UserEntity> userOpt = userRepository.findUserByEmail(email);
        if (userOpt.isEmpty() || !passwordEncoder.matches(password, userOpt.get().getPassword())) {
            return ResponseEntity.status(401).body(Map.of("message", "Email hoặc mật khẩu không chính xác!"));
        }

        UserEntity user = userOpt.get();
        if (user.getStatus() != null && user.getStatus() == 0) {
            return ResponseEntity.status(403).body(Map.of("message", "Tài khoản của bạn đang tạm khóa!"));
        }

        authenticateUserSession(user, request);
        String displayName = (user.getUsername() != null && !user.getUsername().isBlank())
                ? user.getUsername()
                : user.getUsername();

        return ResponseEntity.ok(Map.of("status", "success", "fullName", displayName));
    }

    // 2. Đăng ký AJAX (Mã hóa mật khẩu bằng passwordEncoder.encode trước khi lưu DB)
    @PostMapping("/api/public/auth/register")
    @ResponseBody
    public ResponseEntity<?> register(@RequestBody Map<String, String> payload, HttpServletRequest request) {
        String fullName = payload.getOrDefault("fullName", "").trim();
        String email = payload.getOrDefault("email", "").trim().toLowerCase();
        String password = payload.getOrDefault("password", "");

        if (fullName.isEmpty() || email.isEmpty() || password.length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("message", "Vui lòng nhập họ tên, email hợp lệ và mật khẩu từ 6 ký tự!"));
        }

        if (userRepository.findUserByEmail(email).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email này đã được đăng ký trước đó!"));
        }

        UserEntity newUser = new UserEntity();
        newUser.setUsername(fullName);
        newUser.setEmail(email);
        newUser.setPassword(passwordEncoder.encode(password)); // Băm mật khẩu chuẩn Spring Security
        newUser.setStatus(1);

        UserEntity saved = userRepository.save(newUser);
        authenticateUserSession(saved, request);

        return ResponseEntity.ok(Map.of("status", "success", "fullName", saved.getUsername()));
    }

    // 3. Đăng xuất Frontend
    @GetMapping("/fontend/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return "redirect:/";
    }

    private void authenticateUserSession(UserEntity user, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authToken);
        SecurityContextHolder.setContext(context);

        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        session.setAttribute("user", user);
    }
}
