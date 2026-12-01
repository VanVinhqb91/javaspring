package vpasound.com.backend.contents.service;

import java.util.List;
import vpasound.com.core.entity.CmsBlockEntity;

public interface CmsBlockService {
	
	public List<CmsBlockEntity> listAllCmsBlock();
	
	public Integer createCmsBlock(CmsBlockEntity cmsBlockEntity);
	
	public CmsBlockEntity findCmsBlockById(Integer id);
	
	public void updateCmsBlockById(CmsBlockEntity cmsBlockEntity, Integer id);
}
