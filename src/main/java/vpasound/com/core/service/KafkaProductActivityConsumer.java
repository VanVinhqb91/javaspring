package vpasound.com.core.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import vpasound.com.core.dto.response.fontend.ProductViewKafkaResponseDto;
import vpasound.com.core.entity.UserProductActivityEntity;
import vpasound.com.core.repository.ProductRepository;
import vpasound.com.core.repository.UserProductActivityRepository;

@Service
@RequiredArgsConstructor
public class KafkaProductActivityConsumer {
    
    private final UserProductActivityRepository activityRepository;
    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @KafkaListener(
        topics = "vpa_tracking_activity", 
        groupId = "vpa-activity-product-click-detail-01",
        containerFactory = "KafkaListenerContainerFactory",
        concurrency = "3"
    )
    public void listenProductActivity(List<String> listRawJson) {
        System.out.println("📥 [PRODUCT-CONSUMER] Nhận được lô gồm: " + listRawJson.size() + " tin nhan.");

        List<UserProductActivityEntity> entityList = new ArrayList<>();
        Map<Long, Integer> viewCountMap = new HashMap<>();
        for (String rawJson : listRawJson) {
	        try {
	            ProductViewKafkaResponseDto event = objectMapper.readValue(rawJson, ProductViewKafkaResponseDto.class);
	            
	            UserProductActivityEntity entity = UserProductActivityEntity.builder()
	                    .productId(event.getId())
	                    .productName(event.getName())
	                    .price(event.getPrice())
	                    .qty(event.getQty())
	                    .activityType(event.getActivityType())
	                    .timestamp(event.getTimestamp())
	                    .build();
	            entityList.add(entity);
	            
	            // Chỉ cộng dồn lượt xem nếu đúng loại hoạt động là PRODUCT_VIEW và có productId hợp lệ
	            if (event.getId() != null && "PRODUCT_VIEW".equalsIgnoreCase(event.getActivityType())) {
	                viewCountMap.merge(event.getId(), 1, Integer::sum);
	            }
	        } catch (Exception e) {
	        		System.out.println("[PRODUCT-CONSUMER] Lỗi giải mã JSON lẻ: " + e.getMessage());
	        }
        }
        if (!entityList.isEmpty()) {
        	// 1. Luu log luot xem tung san pham
            activityRepository.saveAllAndFlush(entityList);
            
            // 2. Cộng dồn tổng lượt xem mới vào cột 'views' của bảng product
            viewCountMap.forEach((productId, count) -> {
                productRepository.incrementProductViews(productId, count);
            });
            System.out.println("✅ [PRODUCT-CONSUMER] Đã ghi gom cụm thành công " + entityList.size() + " dòng vào Database.");
        }
    }
}
