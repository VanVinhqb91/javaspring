package vpasound.com.core.api;

import java.time.LocalDateTime;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.CatalogSearchKeywordEntity;
import vpasound.com.core.repository.CatalogSearchKeywordRepository;

@RestController
@RequestMapping("/api/public/search")
@RequiredArgsConstructor
public class CatalogSearchKeywordRestController {
	private final CatalogSearchKeywordRepository keywordRepository;

    @PostMapping("/log")
    @Transactional
    public ResponseEntity<Void> logKeyword(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int resultCount
    ) {
        if (keyword == null || keyword.trim().length() < 2) {
            return ResponseEntity.ok().build();
        }

        String cleanKeyword = keyword.trim().replaceAll("\\s+", " ");
        String normalized = cleanKeyword.toLowerCase();

        keywordRepository.upsertSearchKeyword(cleanKeyword, normalized, resultCount);

        return ResponseEntity.ok().build();
    }
}
