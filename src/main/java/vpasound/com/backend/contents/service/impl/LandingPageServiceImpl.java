package vpasound.com.backend.contents.service.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import lombok.AllArgsConstructor;
import vpasound.com.backend.contents.service.LandingPageService;
import vpasound.com.core.entity.LandingPageEntity;
import vpasound.com.core.repository.LandingPageRepository;

@Service
@AllArgsConstructor
public class LandingPageServiceImpl implements LandingPageService{

	private final LandingPageRepository landingPageRepository;
	
	@Override
	public List<LandingPageEntity> listAllPage() {
		List<LandingPageEntity> listPages = landingPageRepository.findAll();
		return listPages;
	}
	
	public String formatDateTime() {
		LocalDateTime now = LocalDateTime.now();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
		String formattedDate = now.format(formatter);
		return formattedDate;
	}
	
	@Override
	public void createPage(LandingPageEntity landingPageEntity) {
		
		landingPageEntity.setCreatedAt(this.formatDateTime());
		landingPageEntity.setUpdatedAt(this.formatDateTime());
		landingPageRepository.save(landingPageEntity);
	}
	
	@Override
	public LandingPageEntity findPageById(Integer id) {
		LandingPageEntity landingPageEntity = landingPageRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Khong tim thay Page Id: " + id));
		if (Objects.nonNull(landingPageEntity))
			return landingPageEntity;
		return null;
	}
	
	@Override
	public void updatePageById(LandingPageEntity landingPageEntity, Integer id) {
		LandingPageEntity pEntity = this.findPageById(id);
		LandingPageEntity updatePage = pEntity.toBuilder()
				.pageName(landingPageEntity.getPageName())
				.slug(landingPageEntity.getSlug())
				.status(landingPageEntity.getStatus())
				.title(landingPageEntity.getTitle())
				.codeHtml(landingPageEntity.getCodeHtml())
				.updatedAt(this.formatDateTime())
				.build();
		landingPageRepository.save(updatePage);
	}
}
