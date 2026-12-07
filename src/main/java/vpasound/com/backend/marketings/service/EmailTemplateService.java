package vpasound.com.backend.marketings.service;

import java.util.List;
import java.util.Map;

import vpasound.com.core.entity.EmailTemplateEntity;

public interface EmailTemplateService {
	
	List<EmailTemplateEntity> getAllOrInitDefaults();

    String renderContent(String templateText, Map<String, String> variables);

    void sendTemplateEmail(String toEmail, String templateCode, Map<String, String> variables) throws Exception;
}
