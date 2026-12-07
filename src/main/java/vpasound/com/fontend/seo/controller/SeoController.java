package vpasound.com.fontend.seo.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.*;
import vpasound.com.core.repository.*;

@RestController
@RequiredArgsConstructor
public class SeoController {

    private final SeoSiteMapRepository seoConfigRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final NewsRepository newsRepository;

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String getRobotsTxt(HttpServletRequest request) {
        return seoConfigRepository.findById(1)
                .map(SeoSiteMapEntity::getRobotsContent)
                .filter(content -> content != null && !content.isBlank())
                .orElseGet(() -> "User-agent: *\nDisallow: /backend/\nAllow: /\nSitemap: " + getBaseUrl(request) + "/sitemap.xml\n");
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String getSitemapXml(HttpServletRequest request) {
    	SeoSiteMapEntity cfg = seoConfigRepository.findById(1).orElseGet(SeoSiteMapEntity::new);
        String baseUrl = getBaseUrl(request);
        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://sitemaps.org\">\n");

        appendUrl(xml, baseUrl + "/", today, "daily", "1.0");
        appendUrl(xml, baseUrl + "/danh-muc", today, "daily", "0.9");
        appendUrl(xml, baseUrl + "/thuong-hieu", today, "weekly", "0.8");
        appendUrl(xml, baseUrl + "/tin-tuc", today, "daily", "0.8");

        for (CategoryEntity cat : categoryRepository.findAll()) {
            if (cat.getStatus() != null && cat.getStatus() == 1 && cat.getSlug() != null) {
                appendUrl(xml, baseUrl + "/danh-muc/" + escapeXml(cat.getSlug()), today, cfg.getCategoryChangefreq(), cfg.getCategoryPriority());
            }
        }
        for (BrandEntity brand : brandRepository.findAll()) {
            if (brand.getStatus() != null && brand.getStatus() == 1 && brand.getSlug() != null) {
                appendUrl(xml, baseUrl + "/brand/" + escapeXml(brand.getSlug()), today, cfg.getBrandChangefreq(), cfg.getBrandPriority());
            }
        }
        for (ProductEntity prod : productRepository.findAll()) {
            if (prod.getStatus() != null && prod.getStatus() == 1 && prod.getSlug() != null) {
                appendUrl(xml, baseUrl + "/san-pham/" + escapeXml(prod.getSlug()) + "-sid" + prod.getId() + ".html", today, cfg.getProductChangefreq(), cfg.getProductPriority());
            }
        }
        for (NewsEntity news : newsRepository.findAll()) {
            if (news.getStatus() != null && news.getStatus() == 1 && news.getSlug() != null) {
                String lastMod = news.getUpdatedAt() != null ? news.getUpdatedAt().toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE) : today;
                appendUrl(xml, baseUrl + "/tin-tuc/" + escapeXml(news.getSlug()) + ".html", lastMod, cfg.getNewsChangefreq(), cfg.getNewsPriority());
            }
        }

        xml.append("</urlset>");
        return xml.toString();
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
