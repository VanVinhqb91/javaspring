package vpasound.com.core.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.CmsBlockEntity;

public interface CmsBlockRepository extends JpaRepository<CmsBlockEntity, Integer>{
	Optional<CmsBlockEntity> findByIdentifierAndStatusTrue(String identifier);
	
	boolean existsByIdentifier(String identifier);
}
