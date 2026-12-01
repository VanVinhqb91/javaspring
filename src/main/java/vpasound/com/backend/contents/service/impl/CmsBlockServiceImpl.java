package vpasound.com.backend.contents.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import vpasound.com.backend.contents.service.CmsBlockService;
import vpasound.com.core.entity.CmsBlockEntity;
import vpasound.com.core.entity.LandingPageEntity;
import vpasound.com.core.repository.CmsBlockRepository;

@Service
@RequiredArgsConstructor
public class CmsBlockServiceImpl implements CmsBlockService{
	
	private final CmsBlockRepository cmsBlockRepository;
	
	@Override
	public List<CmsBlockEntity> listAllCmsBlock() {
		return cmsBlockRepository.findAll();
	}
	
	@Override
	public Integer createCmsBlock(CmsBlockEntity cmsBlockEntity) {
		if (cmsBlockRepository.existsByIdentifier(cmsBlockEntity.getIdentifier())) {
	        throw new IllegalArgumentException("Identifier đã tồn tại: " + cmsBlockEntity.getIdentifier());
	    }
		
		CmsBlockEntity blockEntity = cmsBlockRepository.save(cmsBlockEntity);
		return blockEntity.getId();
	}
	
	@Override
	public CmsBlockEntity findCmsBlockById(Integer id) {
		Optional<CmsBlockEntity> cmsBlock = cmsBlockRepository.findById(id);
		if (cmsBlock.isPresent()) return cmsBlock.get();
		return null;
	}
	
	@Override
	public void updateCmsBlockById(CmsBlockEntity cmsBlockEntity, Integer id) {
		CmsBlockEntity pEntity = this.findCmsBlockById(id);
		CmsBlockEntity updateCmsBlock = pEntity.toBuilder()
				.title(cmsBlockEntity.getTitle())
				.identifier(cmsBlockEntity.getIdentifier())
				.content(cmsBlockEntity.getContent())
				.status(cmsBlockEntity.getStatus())
				.build();
		cmsBlockRepository.save(updateCmsBlock);
	}
}
