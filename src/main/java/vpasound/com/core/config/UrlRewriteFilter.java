package vpasound.com.core.config;

import java.io.IOException;
import java.util.Optional;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.UrlRewriteEntity;
import vpasound.com.core.repository.UrlRewriteRepository;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class UrlRewriteFilter extends OncePerRequestFilter {

    private final UrlRewriteRepository urlRewriteRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();

        // Bỏ qua các đường dẫn Admin, API, và file tĩnh (css, js, ảnh, uploads)
        if (uri.startsWith("/backend") || uri.startsWith("/api/")
                || uri.startsWith("/css/") || uri.startsWith("/js/")
                || uri.startsWith("/images/") || uri.startsWith("/uploads/")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Chuẩn hóa đường dẫn có dấu / ở đầu (VD: /faital-sale)
        String normalizedPath = uri.startsWith("/") ? uri : "/" + uri;
        Optional<UrlRewriteEntity> rewriteOpt = urlRewriteRepository.findByRequestPath(normalizedPath);

        if (rewriteOpt.isPresent()) {
            UrlRewriteEntity rule = rewriteOpt.get();
            String target = rule.getTargetPath().trim();

            if (rule.getRedirectType() == 301) {
                response.setStatus(HttpServletResponse.SC_MOVED_PERMANENTLY);
                response.setHeader("Location", target);
                return;
            } else if (rule.getRedirectType() == 302) {
                response.sendRedirect(target);
                return;
            } else {
                // RedirectType == 0: Internal Rewrite (Giữ nguyên URL trên thanh địa chỉ, nạp nội dung trang đích)
                request.getRequestDispatcher(target).forward(request, response);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
