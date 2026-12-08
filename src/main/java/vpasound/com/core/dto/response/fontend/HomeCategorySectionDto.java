package vpasound.com.core.dto.response.fontend;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vpasound.com.core.entity.CategoryEntity;
import vpasound.com.core.entity.ProductEntity;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeCategorySectionDto {

	private CategoryEntity parentCategory;
    private List<CategoryEntity> subCategories;
    private List<ProductEntity> products; // Tối đa 9 sản phẩm đại diện cho khối
}
