package vpasound.com.core.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "sale_order_credit_memos")
@Getter
@Setter
public class OrderCreditMemoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "credit_memo_code", nullable = false, unique = true)
    private String creditMemoCode; // VD: CM-000001

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "order_code", nullable = false)
    private Integer orderCode;

    @Column(name = "bill_to_name", nullable = false)
    private String billToName;

    @Column(name = "refund_amount", nullable = false)
    private Double refundAmount;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "return_to_stock")
    private Boolean returnToStock = true;

    @Column(name = "status")
    private String status = "Refunded";

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
