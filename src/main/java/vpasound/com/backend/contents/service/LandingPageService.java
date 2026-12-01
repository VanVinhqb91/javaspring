package vpasound.com.backend.contents.service;

import java.util.List;

import vpasound.com.core.entity.LandingPageEntity;

public interface LandingPageService {

	public List<LandingPageEntity> listAllPage();
	
	public void createPage(LandingPageEntity landingPageEntity);
	
	public LandingPageEntity findPageById(Integer id);
	
	public void updatePageById(LandingPageEntity landingPageEntity, Integer id);
}
