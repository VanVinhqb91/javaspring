package vpasound.com.backend.marketings.controller;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.*;
import vpasound.com.core.repository.*;

@Controller
@RequestMapping("/backend/marketings/seo")
@RequiredArgsConstructor
public class AdminSeoController {

    private final SeoSiteMapRepository seoConfigRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final NewsRepository newsRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Trang quản lý SEO & Site Map (Marketing -> SEO & Search -> Site Map)
    @GetMapping("/sitemap")
    public String showSeoManager(HttpServletRequest request, Model model) {
        SeoSiteMapEntity config = getOrCreateConfig(request);
        model.addAttribute("seoConfig", config);
        model.addAttribute("baseUrl", getBaseUrl(request));
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/marketings/seo/sitemap";
    }

    // 2. Lưu cấu hình SEO & Sinh lại file sitemap.xml + robots.txt
    @PostMapping("/sitemap/generate")
    public String generateSitemapAndSave(
            @ModelAttribute("seoConfig") SeoSiteMapEntity formConfig,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            String baseUrl = getBaseUrl(request);
            SeoSiteMapEntity config = getOrCreateConfig(request);

            config.setProductPriority(formConfig.getProductPriority());
            config.setProductChangefreq(formConfig.getProductChangefreq());
            config.setCategoryPriority(formConfig.getCategoryPriority());
            config.setCategoryChangefreq(formConfig.getCategoryChangefreq());
            config.setBrandPriority(formConfig.getBrandPriority());
            config.setBrandChangefreq(formConfig.getBrandChangefreq());
            config.setNewsPriority(formConfig.getNewsPriority());
            config.setNewsChangefreq(formConfig.getNewsChangefreq());
            config.setRobotsContent(formConfig.getRobotsContent());

            // Xây dựng nội dung XML Sitemap
            String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
            StringBuilder xml = new StringBuilder();
            xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            xml.append("<urlset xmlns=\"http://sitemaps.org\">\n");

            int urlCount = 0;

            // Trang tĩnh
            appendUrl(xml, baseUrl + "/", today, "daily", "1.0"); urlCount++;
            appendUrl(xml, baseUrl + "/danh-muc", today, "daily", "0.9"); urlCount++;
            appendUrl(xml, baseUrl + "/thuong-hieu", today, "weekly", "0.8"); urlCount++;
            appendUrl(xml, baseUrl + "/tin-tuc", today, "daily", "0.8"); urlCount++;

            // Danh mục
            List<CategoryEntity> categories = categoryRepository.findAll();
            for (CategoryEntity cat : categories) {
                if (cat.getStatus() != null && cat.getStatus() == 1 && cat.getSlug() != null) {
                    appendUrl(xml, baseUrl + "/danh-muc/" + escapeXml(cat.getSlug()), today, config.getCategoryChangefreq(), config.getCategoryPriority());
                    urlCount++;
                }
            }

            // Thương hiệu
            List<BrandEntity> brands = brandRepository.findAll();
            for (BrandEntity brand : brands) {
                if (brand.getStatus() != null && brand.getStatus() == 1 && brand.getSlug() != null) {
                    appendUrl(xml, baseUrl + "/brand/" + escapeXml(brand.getSlug()), today, config.getBrandChangefreq(), config.getBrandPriority());
                    urlCount++;
                }
            }

            // Sản phẩm
            List<ProductEntity> products = productRepository.findAll();
            for (ProductEntity prod : products) {
                if (prod.getStatus() != null && prod.getStatus() == 1 && prod.getSlug() != null) {
                    appendUrl(xml, baseUrl + "/san-pham/" + escapeXml(prod.getSlug()) + "-sid" + prod.getId() + ".html", today, config.getProductChangefreq(), config.getProductPriority());
                    urlCount++;
                }
            }

            // Tin tức & Dự án
            List<NewsEntity> newsList = newsRepository.findAll();
            for (NewsEntity news : newsList) {
                if (news.getStatus() != null && news.getStatus() == 1 && news.getSlug() != null) {
                    String lastMod = news.getUpdatedAt() != null ? news.getUpdatedAt().toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE) : today;
                    appendUrl(xml, baseUrl + "/tin-tuc/" + escapeXml(news.getSlug()) + ".html", lastMod, config.getNewsChangefreq(), config.getNewsPriority());
                    urlCount++;
                }
            }

            xml.append("</urlset>");

            // Xuất ra file vật lý public/sitemap.xml & public/robots.txt
            Path publicDir = Paths.get("public");
            if (!Files.exists(publicDir)) {
                Files.createDirectories(publicDir);
            }
            Files.writeString(publicDir.resolve("sitemap.xml"), xml.toString(), StandardCharsets.UTF_8);

            if (config.getRobotsContent() != null && !config.getRobotsContent().isBlank()) {
                Files.writeString(publicDir.resolve("robots.txt"), config.getRobotsContent(), StandardCharsets.UTF_8);
            }

            config.setTotalUrls(urlCount);
            config.setLastGeneratedAt(LocalDateTime.now());
            seoConfigRepository.save(config);

            redirectAttributes.addFlashAttribute("successMessage",
                    "The sitemap \"sitemap.xml\" has been generated successfully (" + urlCount + " URLs indexed).");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi sinh Sitemap: " + e.getMessage());
        }

        return "redirect:" + secretUrlKeyAdmin.url("/backend/marketings/seo/sitemap");
    }

    private SeoSiteMapEntity getOrCreateConfig(HttpServletRequest request) {
        return seoConfigRepository.findById(1).orElseGet(() -> {
        	SeoSiteMapEntity def = new SeoSiteMapEntity();
            def.setId(1);
            def.setRobotsContent(
                    "User-agent: *\n" +
                    "Disallow: /backend/\n" +
                    "Disallow: /gio-hang\n" +
                    "Disallow: /thanh-toan\n" +
                    "Disallow: /api/\n" +
                    "Disallow: /*?*\n\n" +
                    "Allow: /\n\n" +
                    "Sitemap: " + getBaseUrl(request) + "/sitemap.xml\n"
            );
            return seoConfigRepository.save(def);
        });
    }

    private void appendUrl(StringBuilder xml, String loc, String lastmod, String changefreq, String priority) {
        xml.append("  <url>\n")
           .append("    <loc>").append(loc).append("</loc>\n")
           .append("    <lastmod>").append(lastmod).append("</lastmod>\n")
           .append("    <changefreq>").append(changefreq).append("</changefreq>\n")
           .append("    <priority>").append(priority).append("</priority>\n")
           .append("  </url>\n");
    }

    private String getBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int serverPort = request.getServerPort();
        if ((scheme.equals("http") && serverPort == 80) || (scheme.equals("https") && serverPort == 443)) {
            return scheme + "://" + serverName;
        }
        return scheme + "://" + serverName + ":" + serverPort;
    }

    private String escapeXml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
