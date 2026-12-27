package vpasound.com.backend.marketings.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class GoogleDriveService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${google.drive.api-key:}")
    private String apiKey;

    @Value("${google.drive.folder-id:}")
    private String folderId;

    @Data
    public static class DriveVideoItem {
        private String fileId;
        private String name;
        private String cleanTitle;
        private String thumbnailLink;
        private String webViewLink;
        private String sizeMb;
        private String createdTime;
    }

    public List<DriveVideoItem> listVideosInFolder() {
        List<DriveVideoItem> result = new ArrayList<>();
        if (apiKey == null || apiKey.isBlank() || folderId == null || folderId.isBlank()) {
            return result;
        }

        try {
            String rawQuery = "'" + folderId.trim() + "' in parents and mimeType contains 'video/' and trashed = false";
            String encodedQuery = URLEncoder.encode(rawQuery, StandardCharsets.UTF_8);

            String urlStr = "https://www.googleapis.com/drive/v3/files"
                    + "?q=" + encodedQuery
                    + "&fields=files(id,name,thumbnailLink,webViewLink,size,createdTime)"
                    + "&orderBy=createdTime%20desc"
                    + "&pageSize=50"
                    + "&key=" + apiKey.trim();

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(URI.create(urlStr), Map.class);

            if (response != null && response.get("files") instanceof List<?> files) {
                for (Object obj : files) {
                    if (obj instanceof Map<?, ?> map) {
                        DriveVideoItem item = new DriveVideoItem();
                        String id = String.valueOf(map.get("id"));
                        String name = String.valueOf(map.get("name"));

                        item.setFileId(id);
                        item.setName(name);
                        item.setCleanTitle(name.replaceAll("(?i)\\.(mp4|mov|avi|mkv)$", ""));
                        item.setThumbnailLink(map.get("thumbnailLink") != null ? String.valueOf(map.get("thumbnailLink")) : "");
                        item.setWebViewLink("https://google.com" + id + "/view");

                        if (map.get("size") != null) {
                            long bytes = Long.parseLong(String.valueOf(map.get("size")));
                            item.setSizeMb(String.format("%.1f MB", bytes / (1024.0 * 1024.0)));
                        } else {
                            item.setSizeMb("-");
                        }

                        if (map.get("createdTime") != null) {
                            String rawTime = String.valueOf(map.get("createdTime"));
                            item.setCreatedTime(rawTime.length() >= 10 ? rawTime.substring(0, 10) : rawTime);
                        }

                        result.add(item);
                    }
                }
            }
        } catch (Exception e) {
            log.error("❌ [GOOGLE-DRIVE] Lỗi lấy danh sách video từ Google Drive: {}", e.getMessage());
        }

        return result;
    }
}
