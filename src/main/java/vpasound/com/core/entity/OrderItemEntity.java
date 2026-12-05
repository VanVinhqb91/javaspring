package vpasound.com.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "sale_order_items")
@Getter
@Setter
public class OrderItemEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;
	
	@Column(name = "order_id")
	private Integer orderId;
	
	@Column(name = "product_id")
	private Integer productId;
	
	@Column(name = "product_sku")
	private String productSku;
	
	@Column(name = "combo_id")
	private Integer comboId;
	
	@Column(name = "quantity")
	private Integer quantity;
	
	@Column(name = "price")
	private Integer price;
	
	@Column(name = "subtotal")
	private Long subtotal;
	
	// Thêm vào bên trong OrderItemEntity.java
	@jakarta.persistence.ManyToOne(fetch = jakarta.persistence.FetchType.EAGER)
	@jakarta.persistence.JoinColumn(name = "product_id", insertable = false, updatable = false)
	private ProductEntity product;

	@jakarta.persistence.Transient
	public String getProductName() {
	    return this.product != null ? this.product.getName() : "";
	}
}
