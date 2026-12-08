package vpasound.com.core.entity;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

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
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "catalog_categories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CategoryEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", unique = true)
	private Integer id;
	
	@Column(name = "name")
	private String name;
	
	@Column(name = "description")
	private String description;
	
	@ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    @JsonIgnoreProperties({"children", "parent"})
    private CategoryEntity parent;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<CategoryEntity> children;
    
	@Column(name = "slug")
	private String slug;
	
	@Column(name = "meta_title")
	private String metaTitle;
	
	@Column(name = "status")
	private Integer status;
	
	@Column(name = "url_image")
	private String urlImage;
	
	@Column(name = "meta_keywords")
	private String metaKeywords;
	
	@Column(name = "home_position", nullable = false)
	private Integer homePosition = 0;
	
	@Transient
	@com.fasterxml.jackson.annotation.JsonIgnore
	public String getChildrenNamesSummary() {
	    if (this.children == null || this.children.isEmpty()) {
	        return "Thiết bị chính hãng"; // Câu mặc định nếu danh mục cha chưa có danh mục con
	    }
	    
	    String summary = this.children.stream()
	            .filter(child -> child.getStatus() != null && child.getStatus() == 1)
	            .map(CategoryEntity::getName)
	            .collect(java.util.stream.Collectors.joining(" • "));
	            
	    return summary.isEmpty() ? "Thiết bị chính hãng" : summary;
	}
}
