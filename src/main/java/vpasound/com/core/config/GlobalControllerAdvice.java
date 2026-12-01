package vpasound.com.core.config;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import lombok.RequiredArgsConstructor;
import vpasound.com.core.helper.CmsBlockRenderHelper;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalControllerAdvice {

    private final SecretUrlKeyAdmin secretUrlKeyAdmin;
    
    private final CmsBlockRenderHelper cmsBlockRenderHelper;

    // Hàm này tự động chạy trước khi render bất kỳ file HTML nào
    // Đảm bảo biến "urlSecretKey" luôn luôn có sẵn ngoài Thymeleaf 100%
    @ModelAttribute("urlSecretKey")
    public SecretUrlKeyAdmin addUrlSecretKeyToModel() {
        return secretUrlKeyAdmin;
    }
    
    // Đảm bảo biến "cmsBlock" luôn luôn có sẵn ngoài Thymeleaf 100%
    @ModelAttribute("cmsBlock")
    public CmsBlockRenderHelper getCmsHelper() {
        return cmsBlockRenderHelper;
    }
}
