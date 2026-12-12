package vpasound.com.core.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "catalog_products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", unique = true)
	private Long id;
	
	@Column(name = "name")
	private String name;
	
	@Column(name = "slug", nullable = false, unique = true)
	private String slug;
	
	@Column(name = "url_image")
	private String urlImage;
	
	@Column(name = "qty")
	private Integer qty;
	
	@Column(name = "qty_sold")
	private Integer qtySold;
	
	@Column(name = "sku")
	private String sku;
	
	@Column(name = "category_id")
	private Integer categoryId;
	
	@Column(name = "price")
	private Integer price;
	
	@Column(name = "original_price")
	private Integer originalPrice;
	
	// Hàm tự động tính % giảm giá nếu giá bán < giá niêm yết
	@Transient
	@JsonIgnore
	public Integer getDiscountPercent() {
	    if (this.originalPrice != null && this.price != null 
	            && this.originalPrice > this.price && this.price > 0) {
	        return (int) Math.round(((double) (this.originalPrice - this.price) / this.originalPrice) * 100);
	    }
	    return 0;
	}
	
	@Column(name = "brand_id")
	private Integer brandId;
	
	@Column(name = "url_video")
	private String urlVideo;
	
	@Column(name = "short_description", length = 3000)
	private String shortDescription;
	
	@Column(name = "description", columnDefinition = "LONGTEXT")
	private String description;
	
	@Column(name = "discount")
	private Integer discount;
	
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;
	
	@PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
	
	@Column(name = "updated_at", nullable = false, updatable = false)
	private LocalDateTime updatedAt;
	
	@Column(name = "warranty_months")
	private Integer warrantyMonths;
	
	@Column(name = "stock_status")
	private Integer stockStatus;
	
	@Column(name = "seo_meta_title")
	private String seoMetaTitle;
	
	@Column(name = "seo_meta_keywords")
	private String seoMetaKeywords;
	
	@Column(name = "seo_meta_description")
	private String seoMetaDescription;
	
	@Column(name = "status")
	private Integer status;
	
	@Column(name = "views")
	private Long views;
	
	@OneToMany(mappedBy = "product", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
	@org.hibernate.annotations.BatchSize(size = 20)
	@OrderBy("id ASC")
	private List<ProductAttributeValueEntity> attributeValues = new ArrayList<>();
	
	@JsonIgnore
	@ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id", nullable = true, insertable = false, updatable = false)
    private BrandEntity brand;
	
	@Transient
	@com.fasterxml.jackson.annotation.JsonIgnore
	public String getAttrValueByOrder(Integer displayOrder) {
	    if (this.attributeValues == null || displayOrder == null) {
	        return "";
	    }
	    return this.attributeValues.stream()
	            .filter(item -> item.getAttribute() != null 
	                    && displayOrder.equals(item.getAttribute().getDisplayOrder()))
	            .map(ProductAttributeValueEntity::getAttrValue)
	            .filter(val -> val != null && !val.trim().isEmpty())
	            .findFirst()
	            .orElse("");
	}
	
	@Transient
	@com.fasterxml.jackson.annotation.JsonIgnore
	public List<ProductAttributeValueEntity> getHighlightAttributes() {
	    if (this.attributeValues == null || this.attributeValues.isEmpty()) {
	        return java.util.Collections.emptyList();
	    }
	    return this.attributeValues.stream()
	            .filter(item -> item.getAttribute() != null 
	                    && Boolean.TRUE.equals(item.getAttribute().getIsHighlight())
	                    && item.getAttrValue() != null 
	                    && !item.getAttrValue().trim().isEmpty())
	            .sorted(java.util.Comparator.comparing(
	                    item -> item.getAttribute().getDisplayOrder(),
	                    java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())
	            ))
	            .limit(4)
	            .collect(java.util.stream.Collectors.toList());
	}
	
	@jakarta.persistence.Transient
	public String getYoutubeVideoId() {
	    if (this.urlVideo == null || this.urlVideo.isBlank()) {
	        return null;
	    }
	    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
	        "(?:youtube\\.com/(?:[^/]+/.+/|(?:v|e(?:mbed)?|shorts)/|.*[?&]v=)|youtu\\.be/)([^\"&?/\\s]{11})"
	    );
	    java.util.regex.Matcher matcher = pattern.matcher(this.urlVideo.trim());
	    return matcher.find() ? matcher.group(1) : null;
	}
	
	// Tự động trả về URL ảnh bìa chất lượng cao từ YouTube
    public String getThumbnailYoutube() {
        return "https://i.ytimg.com/vi/" + this.urlVideo + "/default.jpg";
    }
}
