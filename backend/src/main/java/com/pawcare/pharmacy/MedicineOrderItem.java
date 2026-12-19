package com.pawcare.pharmacy;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "medicine_order_items")
public class MedicineOrderItem extends BaseEntity {
    private UUID medicineId;
    private String medicineName;
    private int quantity;
    private BigDecimal unitPrice;
}
