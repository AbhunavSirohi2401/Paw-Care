package com.pawcare.pharmacy;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "medicine_orders")
public class MedicineOrder extends BaseEntity {
    private UUID pharmacyId;
    private UUID ownerId;
    private String ownerName;
    private String pharmacyName;
    private UUID prescriptionId;
    /** PLACED, CONFIRMED, PACKED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED */
    private String status;
    private BigDecimal total;
    private String deliveryAddress;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id", nullable = false)
    private List<MedicineOrderItem> items = new ArrayList<>();
}
