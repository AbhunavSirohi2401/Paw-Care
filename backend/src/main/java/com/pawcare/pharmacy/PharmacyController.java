package com.pawcare.pharmacy;

import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.OrgType;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.common.Strings;
import com.pawcare.medicalrecord.Prescription;
import com.pawcare.medicalrecord.PrescriptionRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.OrgAccess;
import com.pawcare.organization.Organization;
import com.pawcare.organization.OrganizationRepository;
import com.pawcare.pet.PetRepository;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PharmacyController {
    public record MedicineRequest(@NotBlank @Size(max = 160) String name, @Size(max = 160) String manufacturer,
                                  String category, @Size(max = 4000) String description,
                                  @NotNull @DecimalMin("0") BigDecimal price, @Min(0) int stock,
                                  boolean prescriptionRequired, @Size(max = 60) String batchNumber,
                                  LocalDate expiryDate, @Size(max = 500) String photoUrl) {}

    public record OrderItemRequest(@NotNull UUID medicineId, @Min(1) int quantity) {}

    public record OrderRequest(@NotNull UUID pharmacyId, @NotEmpty List<@Valid OrderItemRequest> items,
                               UUID prescriptionId, @NotBlank @Size(max = 300) String deliveryAddress) {}

    public record StatusRequest(@NotBlank String status) {}

    public record MedicineView(Medicine medicine, String pharmacyName, String pharmacyCity) {}

    private static final List<String> FLOW = List.of("PLACED", "CONFIRMED", "PACKED", "OUT_FOR_DELIVERY", "DELIVERED");
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final MedicineRepository medicines;
    private final MedicineOrderRepository orders;
    private final OrganizationRepository orgs;
    private final PrescriptionRepository prescriptions;
    private final PetRepository pets;
    private final NotificationService notifications;
    private final OrgAccess orgAccess;
    private final AuthContext auth;

    @GetMapping("/medicines")
    public List<MedicineView> search(@RequestParam(required = false) UUID pharmacyId,
                                     @RequestParam(required = false) String category,
                                     @RequestParam(required = false) String q) {
        var list = medicines.searchPublic(pharmacyId, Strings.trimToNull(category), Strings.like(q), LocalDate.now(IST));
        var byId = orgs.findAllById(list.stream().map(Medicine::getPharmacyId).distinct().toList()).stream()
                .collect(java.util.stream.Collectors.toMap(Organization::getId, o -> o));
        return list.stream().map(m -> new MedicineView(m, byId.get(m.getPharmacyId()).getName(),
                byId.get(m.getPharmacyId()).getCity())).toList();
    }

    @GetMapping("/pharmacies/{pharmacyId}/medicines")
    public List<Medicine> inventory(@PathVariable UUID pharmacyId) {
        orgAccess.requireMember(pharmacyId);
        return medicines.findByPharmacyIdOrderByNameAsc(pharmacyId);
    }

    @PostMapping("/pharmacies/{pharmacyId}/medicines")
    @ResponseStatus(HttpStatus.CREATED)
    public Medicine add(@PathVariable UUID pharmacyId, @Valid @RequestBody MedicineRequest req) {
        orgAccess.requireMember(pharmacyId);
        Organization org = orgs.findById(pharmacyId).filter(o -> o.getType() == OrgType.PHARMACY)
                .orElseThrow(() -> ApiException.notFound("Pharmacy"));
        Medicine m = new Medicine();
        m.setPharmacyId(org.getId());
        apply(m, req);
        return medicines.save(m);
    }

    @PutMapping("/pharmacies/{pharmacyId}/medicines/{id}")
    @Transactional
    public Medicine update(@PathVariable UUID pharmacyId, @PathVariable UUID id, @Valid @RequestBody MedicineRequest req) {
        orgAccess.requireMember(pharmacyId);
        Medicine m = medicines.findById(id).filter(x -> x.getPharmacyId().equals(pharmacyId))
                .orElseThrow(() -> ApiException.notFound("Medicine"));
        apply(m, req);
        return m;
    }

    @DeleteMapping("/pharmacies/{pharmacyId}/medicines/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID pharmacyId, @PathVariable UUID id) {
        orgAccess.requireMember(pharmacyId);
        medicines.findById(id).filter(x -> x.getPharmacyId().equals(pharmacyId)).ifPresent(medicines::delete);
    }

    private static void apply(Medicine m, MedicineRequest r) {
        if (r.prescriptionRequired() && (Strings.isBlank(r.batchNumber()) || r.expiryDate() == null)) {
            throw ApiException.badRequest("Prescription medicines need batch number and expiry date");
        }
        m.setName(r.name());
        m.setManufacturer(r.manufacturer());
        m.setCategory(r.category());
        m.setDescription(r.description());
        m.setPrice(r.price());
        m.setStock(r.stock());
        m.setPrescriptionRequired(r.prescriptionRequired());
        m.setBatchNumber(r.batchNumber());
        m.setExpiryDate(r.expiryDate());
        m.setPhotoUrl(r.photoUrl());
    }

    @PostMapping("/medicine-orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public MedicineOrder placeOrder(@Valid @RequestBody OrderRequest req) {
        UUID uid = auth.userId();
        Organization pharmacy = orgs.findById(req.pharmacyId())
                .filter(o -> o.getType() == OrgType.PHARMACY && o.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(() -> ApiException.notFound("Pharmacy"));
        LocalDate today = LocalDate.now(IST);
        Prescription rx = null;
        if (req.prescriptionId() != null) {
            rx = prescriptions.findById(req.prescriptionId()).orElseThrow(() -> ApiException.notFound("Prescription"));
            UUID petOwner = pets.findById(rx.getPetId()).map(p -> p.getOwnerId()).orElse(null);
            if (!uid.equals(petOwner)) throw ApiException.notFound("Prescription");
            if (!rx.isValidOn(today)) throw ApiException.badRequest("This prescription expired on " + rx.getValidUntil());
        }
        MedicineOrder order = new MedicineOrder();
        order.setPharmacyId(pharmacy.getId());
        order.setPharmacyName(pharmacy.getName());
        order.setOwnerId(uid);
        order.setOwnerName(auth.name());
        order.setPrescriptionId(rx == null ? null : rx.getId());
        order.setDeliveryAddress(req.deliveryAddress());
        order.setStatus("PLACED");
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest i : req.items()) {
            Medicine m = medicines.findById(i.medicineId()).filter(x -> x.getPharmacyId().equals(pharmacy.getId()))
                    .orElseThrow(() -> ApiException.notFound("Medicine"));
            if (m.getExpiryDate() != null && m.getExpiryDate().isBefore(today)) {
                throw ApiException.badRequest(m.getName() + " has expired and cannot be sold");
            }
            if (m.isPrescriptionRequired()) {
                if (rx == null) throw ApiException.badRequest(m.getName() + " requires a valid veterinary prescription");
                String name = m.getName().toLowerCase();
                boolean onRx = rx.getItems().stream().anyMatch(it -> {
                    String p = it.getMedicineName().toLowerCase();
                    return p.contains(name) || name.contains(p) || name.split(" ")[0].equals(p.split(" ")[0]);
                });
                if (!onRx) throw ApiException.badRequest(m.getName() + " is not on the selected prescription");
            }
            if (m.getStock() < i.quantity()) throw ApiException.conflict("Only " + m.getStock() + " units of " + m.getName() + " left");
            m.setStock(m.getStock() - i.quantity());
            MedicineOrderItem item = new MedicineOrderItem();
            item.setMedicineId(m.getId());
            item.setMedicineName(m.getName());
            item.setQuantity(i.quantity());
            item.setUnitPrice(m.getPrice());
            order.getItems().add(item);
            total = total.add(m.getPrice().multiply(BigDecimal.valueOf(i.quantity())));
        }
        order.setTotal(total);
        orders.save(order);
        notifications.notify(uid, "ORDER", "Order placed", "Your order with " + pharmacy.getName() + " was placed.", "/pharmacy/orders");
        return order;
    }

    @GetMapping("/medicine-orders")
    public List<MedicineOrder> listOrders(@RequestParam(required = false) String scope,
                                          @RequestParam(required = false) UUID pharmacyId) {
        if ("pharmacy".equals(scope)) {
            if (pharmacyId == null) throw ApiException.badRequest("pharmacyId is required");
            orgAccess.requireMember(pharmacyId);
            return orders.findByPharmacyIdOrderByCreatedAtDesc(pharmacyId);
        }
        return orders.findByOwnerIdOrderByCreatedAtDesc(auth.userId());
    }

    @PutMapping("/medicine-orders/{id}/status")
    @Transactional
    public MedicineOrder updateOrder(@PathVariable UUID id, @Valid @RequestBody StatusRequest req) {
        MedicineOrder o = orders.findById(id).orElseThrow(() -> ApiException.notFound("Order"));
        boolean owner = o.getOwnerId().equals(auth.userId());
        if (Set.of("DELIVERED", "CANCELLED").contains(o.getStatus())) throw ApiException.badRequest("Order is already " + o.getStatus());
        if ("CANCELLED".equals(req.status())) {
            if (!(owner && "PLACED".equals(o.getStatus())) && !orgAccess.isMember(o.getPharmacyId()) && !auth.isAdmin()) {
                throw ApiException.forbidden("This order can no longer be cancelled");
            }
            o.getItems().forEach(i -> medicines.findById(i.getMedicineId()).ifPresent(m -> m.setStock(m.getStock() + i.getQuantity())));
        } else {
            orgAccess.requireMember(o.getPharmacyId());
            int from = FLOW.indexOf(o.getStatus());
            int to = FLOW.indexOf(req.status());
            if (to <= from) throw ApiException.badRequest("Invalid status transition");
        }
        o.setStatus(req.status());
        if (!owner) {
            notifications.notify(o.getOwnerId(), "ORDER", "Order " + req.status().toLowerCase().replace('_', ' '),
                    "Order from " + o.getPharmacyName(), "/pharmacy/orders");
        }
        return o;
    }

    @GetMapping("/meta/medicine-categories")
    public Map<String, List<String>> categories() {
        return Map.of("categories", List.of("ANTIBIOTIC", "ANTIPARASITIC", "PAIN_RELIEF", "SUPPLEMENT", "SKIN_CARE",
                "VACCINE", "DIGESTIVE", "EYE_EAR", "OTHER"));
    }
}
