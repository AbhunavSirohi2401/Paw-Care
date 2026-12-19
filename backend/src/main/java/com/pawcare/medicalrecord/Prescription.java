package com.pawcare.medicalrecord;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "prescriptions")
public class Prescription extends BaseEntity {
    private UUID petId;
    private UUID doctorId;
    private String doctorName;
    private UUID appointmentId;
    private String notes;
    private LocalDate issuedDate;
    private LocalDate validUntil;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "prescription_id", nullable = false)
    private List<PrescriptionItem> items = new ArrayList<>();

    public boolean isValidOn(LocalDate date) {
        return !date.isAfter(validUntil);
    }
}
