package vpasound.com.backend.systems.controller;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.config.SecretUrlKeyAdmin;
import vpasound.com.core.entity.ProductEntity;
import vpasound.com.core.repository.ProductRepository;

@Controller
@RequestMapping("/backend/systems/data-transfer")
@RequiredArgsConstructor
public class DataTransferController {

    private final ProductRepository productRepository;
    private final SecretUrlKeyAdmin secretUrlKeyAdmin;

    // 1. Trang giao diện Export Sản phẩm
    @GetMapping("/export")
    public String showExportPage(Model model) {
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/systems/data_transfer/export";
    }

    // 2. Xử lý tải xuống file CSV Sản phẩm
    @PostMapping("/export/download")
    public void exportProductsCsv(HttpServletResponse response) throws Exception {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = "vpasound_products_" + timestamp + ".csv";

        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

        // Ghi UTF-8 BOM để mở trực tiếp trên Excel tiếng Việt không bị lỗi font
        response.getOutputStream().write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8))) {
            writer.println("sku,name,price,original_price,qty,category_id,brand_id,warranty_months,status,short_description");
            List<ProductEntity> products = productRepository.findAll();
            for (ProductEntity p : products) {
                writer.printf("%s,%s,%d,%d,%d,%s,%s,%d,%d,%s%n",
                        escapeCsv(p.getSku()),
                        escapeCsv(p.getName()),
                        p.getPrice() != null ? p.getPrice() : 0,
                        p.getOriginalPrice() != null ? p.getOriginalPrice() : 0,
                        p.getQty() != null ? p.getQty() : 0,
                        p.getCategoryId() != null ? p.getCategoryId().toString() : "52",
                        p.getBrandId() != null ? p.getBrandId().toString() : "",
                        p.getWarrantyMonths() != null ? p.getWarrantyMonths() : 12,
                        p.getStatus() != null ? p.getStatus() : 1,
                        escapeCsv(p.getShortDescription())
                );
            }
            writer.flush();
        }
    }

    // 3. Trang giao diện Import Sản phẩm
    @GetMapping("/import")
    public String showImportPage(Model model) {
        model.addAttribute("urlSecretKey", secretUrlKeyAdmin);
        return "backend/systems/data_transfer/import";
    }

    // 4. Tải file CSV mẫu chuẩn khớp ID thực tế trong database
    @GetMapping("/import/sample")
    public void downloadSampleProductsCsv(HttpServletResponse response) throws Exception {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"sample_products.csv\"");
        response.getOutputStream().write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8))) {
            writer.println("sku,name,price,original_price,qty,category_id,brand_id,warranty_months,status,short_description");
            writer.println("FAITAL-18XL1800,Củ Loa Bass Rời FaitalPRO 18XL1800 50cm 1600W Từ Neo,11500000,12800000,12,52,1,12,1,\"Củ loa sub hơi 18 inch từ Neodymium cao cấp sản xuất tại Ý\"");
            writer.println("FANE-COLOSSUS-18XB,Củ Loa Sub Rời Fane Colossus 18XB 50cm 1000W Từ Thường,6800000,7500000,15,52,2,12,1,\"Dòng loa sub kinh điển của Anh Quốc, tiếng trầm sâu uy lực\"");
            writer.println("MIDAS-M32R-LIVE,Bàn Mixer Kỹ Thuật Số Midas M32R Live 40 Kênh,54500000,59000000,4,9,4,24,1,\"Bàn trộn kỹ thuật số 40 kênh đầu vào, 16 tiền khuếch đại Midas PRO\"");
        }
    }

    // 5. Xử lý Import file CSV Sản phẩm vào MySQL (Từng dòng độc lập, báo lỗi chi tiết)
    @PostMapping("/import/upload")
    public String processImportProducts(
            @RequestParam String importBehavior, // ADD_UPDATE hoặc DELETE
            @RequestParam("csvFile") MultipartFile file,
            RedirectAttributes redirectAttributes
    ) {
        if (file == null || file.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn file CSV sản phẩm để Import!");
            return "redirect:" + secretUrlKeyAdmin.url("/backend/systems/data-transfer/import");
        }

        int createdCount = 0;
        int updatedCount = 0;
        int deletedCount = 0;
        List<String> errorLogs = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new RuntimeException("File CSV rỗng!");
            }

            String line;
            int rowNum = 1;
            while ((line = reader.readLine()) != null) {
                rowNum++;
                if (line.trim().isEmpty()) continue;

                List<String> cols = parseCsvLine(line);
                try {
                    String sku = getCol(cols, 0);
                    String name = getCol(cols, 1);

                    if (sku.isEmpty()) {
                        errorLogs.add("Dòng " + rowNum + ": Thiếu mã SKU.");
                        continue;
                    }

                    var existingOpt = productRepository.findBySku(sku);

                    // Chế độ Xóa theo SKU
                    if ("DELETE".equals(importBehavior)) {
                        if (existingOpt.isPresent()) {
                            productRepository.delete(existingOpt.get());
                            deletedCount++;
                        }
                        continue;
                    }

                    if (name.isEmpty()) {
                        errorLogs.add("Dòng " + rowNum + " (SKU: " + sku + "): Thiếu tên sản phẩm.");
                        continue;
                    }

                    // Chế độ Thêm mới / Cập nhật theo SKU
                    ProductEntity product = existingOpt.orElseGet(ProductEntity::new);
                    boolean isNew = (product.getId() == null);

                    product.setSku(sku);
                    product.setName(name);
                    if (isNew || product.getSlug() == null || product.getSlug().isBlank()) {
                        product.setSlug(toSlug(name) + "-" + sku.toLowerCase().replaceAll("[^a-z0-9]", ""));
                    }
                    product.setPrice(parseIntSafe(getCol(cols, 2), 0));
                    product.setOriginalPrice(parseIntSafe(getCol(cols, 3), 0));
                    product.setQty(parseIntSafe(getCol(cols, 4), 10));

                    // Bắt buộc có category_id (mặc định là 52 - Củ Loa Rời nếu file CSV bỏ trống)
                    product.setCategoryId(parseIntSafe(getCol(cols, 5), 52));

                    String brandIdStr = getCol(cols, 6);
                    if (!brandIdStr.isEmpty()) {
                        product.setBrandId(parseIntSafe(brandIdStr, null));
                    }

                    // Bắt buộc có warranty_months (mặc định 12 tháng)
                    product.setWarrantyMonths(parseIntSafe(getCol(cols, 7), 12));

                    product.setStatus(parseIntSafe(getCol(cols, 8), 1));

                    String shortDesc = getCol(cols, 9);
                    if (!shortDesc.isEmpty()) {
                        product.setShortDescription(shortDesc);
                    }

                    // Gán giá trị mặc định cho các cột NOT NULL khi tạo mới
                    if (isNew) {
                        if (product.getQtySold() == null) product.setQtySold(0);
                        if (product.getStockStatus() == null) product.setStockStatus(1);
                        if (product.getUrlImage() == null) product.setUrlImage("product_image/product_default.png");
                        if (product.getDescription() == null) product.setDescription(shortDesc != null ? shortDesc : "");
                    }

                    productRepository.save(product);
                    if (isNew) createdCount++;
                    else updatedCount++;

                } catch (Exception rowEx) {
                    Throwable root = rowEx;
                    while (root.getCause() != null) root = root.getCause();
                    errorLogs.add("Dòng " + rowNum + ": " + root.getMessage());
                }
            }

            String summary = String.format("Import sản phẩm hoàn tất! Thêm mới: %d | Cập nhật: %d | Đã xóa: %d", createdCount, updatedCount, deletedCount);
            redirectAttributes.addFlashAttribute("successMessage", summary);
            if (!errorLogs.isEmpty()) {
                redirectAttributes.addFlashAttribute("importErrors", errorLogs);
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi đọc file CSV: " + e.getMessage());
        }

        return "redirect:" + secretUrlKeyAdmin.url("/backend/systems/data-transfer/import");
    }

    // --- CÁC HÀM HỖ TRỢ XỬ LÝ CSV AN TOÀN ---
    private String escapeCsv(String val) {
        if (val == null) return "";
        String clean = val.replace("\r", " ").replace("\n", " ");
        if (clean.contains(",") || clean.contains("\"")) {
            return "\"" + clean.replace("\"", "\"\"") + "\"";
        }
        return clean;
    }

    private List<String> parseCsvLine(String line) {
        if (line.startsWith("\uFEFF")) line = line.substring(1);
        List<String> result = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                result.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        result.add(cur.toString().trim());
        return result;
    }

    private String getCol(List<String> cols, int index) {
        return index < cols.size() ? cols.get(index).trim() : "";
    }

    private Integer parseIntSafe(String str, Integer defaultVal) {
        if (str == null || str.isBlank()) return defaultVal;
        try {
            return Integer.parseInt(str.replaceAll("[^0-9-]", ""));
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    private String toSlug(String input) {
        if (input == null) return "";
        String temp = Normalizer.normalize(input, Normalizer.Form.NFD);
        return Pattern.compile("\\p{InCombiningDiacriticalMarks}+").matcher(temp).replaceAll("")
                .toLowerCase().replaceAll("đ", "d").replaceAll("[^a-z0-9\\s-]", "")
                .trim().replaceAll("\\s+", "-");
    }
}
