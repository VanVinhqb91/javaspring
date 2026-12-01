package vpasound.com.core.helper;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vpasound.com.core.entity.CmsBlockEntity;
import vpasound.com.core.repository.CmsBlockRepository;

@Component
@RequiredArgsConstructor
public class CmsBlockRenderHelper {
	
	private final CmsBlockRepository blockRepository;

    public String getBlock(String identifier) {
        return blockRepository.findByIdentifierAndStatusTrue(identifier)
                .map(CmsBlockEntity::getContent)
                .orElse("");
    }
}
