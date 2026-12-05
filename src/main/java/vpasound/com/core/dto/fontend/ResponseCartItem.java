package vpasound.com.core.dto.fontend;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResponseCartItem {
    
    private Long productId;
    private String name;
    private String slug;
    private String urlImage;
    private Integer price;
    private int qty;

    public Long getSubTotal() {
        if (price == null) return 0L;
        return price.longValue() * qty;
    }
}
