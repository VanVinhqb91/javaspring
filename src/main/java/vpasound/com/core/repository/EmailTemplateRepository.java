package vpasound.com.core.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vpasound.com.core.entity.EmailTemplateEntity;

public interface EmailTemplateRepository extends JpaRepository<EmailTemplateEntity, Long> {
    Optional<EmailTemplateEntity> findByTemplateCode(String templateCode);
}
