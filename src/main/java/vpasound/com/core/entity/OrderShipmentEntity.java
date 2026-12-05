package vpasound.com.core.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "sale_order_shipments")
@Getter
@Setter
public class OrderShipmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_code", nullable = false, unique = true)
    private String shipmentCode; // VD: SHP-000001

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "order_code", nullable = false)
    private Integer orderCode;

    @Column(name = "ship_to_name", nullable = false)
    private String shipToName;

    @Column(name = "carrier_name", nullable = false)
    private String carrierName; // Đơn vị vận chuyển (Viettel Post, Chành xe, VPA Giao tận nơi...)

    @Column(name = "tracking_number")
    private String trackingNumber; // Mã vận đơn / SĐT nhà xe

    @Column(name = "total_qty")
    private Integer totalQty = 0;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @Column(name = "status")
    private String status = "Shipped";

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
