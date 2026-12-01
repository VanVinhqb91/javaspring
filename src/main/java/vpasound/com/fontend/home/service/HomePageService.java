package vpasound.com.fontend.home.service;

import java.util.List;

import vpasound.com.core.entity.BrandEntity;

public interface HomePageService {
	
	public String getConfigByKey(String key);
	
	public String login(String email, String password);
	
	public List<BrandEntity> listAllBrand();
}
