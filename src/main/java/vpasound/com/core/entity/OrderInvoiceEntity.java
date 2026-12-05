package vpasound.com.core.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "sale_order_invoices")
@Getter
@Setter
public class OrderInvoiceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_code", nullable = false, unique = true)
    private String invoiceCode; // VD: INV-000001

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "order_code", nullable = false)
    private Integer orderCode;

    @Column(name = "bill_to_name", nullable = false)
    private String billToName;

    @Column(name = "grand_total", nullable = false)
    private Double grandTotal;

    @Column(name = "status")
    private String status = "Paid";

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
