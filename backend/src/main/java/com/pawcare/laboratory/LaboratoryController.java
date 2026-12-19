package com.pawcare.laboratory;

import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.OrgType;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.medicalrecord.MedicalRecord;
import com.pawcare.medicalrecord.MedicalRecordRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.OrgAccess;
import com.pawcare.organization.Organization;
import com.pawcare.organization.OrganizationRepository;
import com.pawcare.pet.Pet;
import com.pawcare.pet.PetRepository;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class LaboratoryController {
    public record TestRequest(@NotBlank @Size(max = 160) String name, @NotBlank String category,
                              @Size(max = 2000) String description, String sampleType,
                              @NotNull @DecimalMin("0") BigDecimal price, boolean homeCollection, Integer turnaroundHours) {}

    public record LabBookingRequest(@NotNull UUID petId, @NotNull UUID testId, @NotNull Instant scheduledAt,
                                    boolean homeCollection, @Size(max = 300) String address) {}

    public record StatusRequest(@NotBlank String status) {}

    public record LabReportRequest(@NotNull UUID bookingId, @NotBlank @Size(max = 8000) String summary,
                                   @Size(max = 500) String reportUrl) {}

    private static final Set<String> LAB_STATUSES = Set.of("CONFIRMED", "SAMPLE_COLLECTED", "CANCELLED");

    private final DiagnosticTestRepository tests;
    private final LabBookingRepository bookings;
    private final OrganizationRepository orgs;
    private final PetRepository pets;
    private final MedicalRecordRepository records;
    private final NotificationService notifications;
    private final OrgAccess orgAccess;
    private final AuthContext auth;

    @GetMapping("/laboratories/{labId}/tests")
    public List<DiagnosticTest> listTests(@PathVariable UUID labId) {
        return tests.findByLaboratoryIdOrderByCategoryAscNameAsc(labId);
    }

    @PostMapping("/laboratories/{labId}/tests")
    @ResponseStatus(HttpStatus.CREATED)
    public DiagnosticTest addTest(@PathVariable UUID labId, @Valid @RequestBody TestRequest req) {
        orgAccess.requireMember(labId);
        DiagnosticTest t = new DiagnosticTest();
        t.setLaboratoryId(labId);
        applyTest(t, req);
        return tests.save(t);
    }

    @PutMapping("/laboratories/{labId}/tests/{testId}")
    @Transactional
    public DiagnosticTest updateTest(@PathVariable UUID labId, @PathVariable UUID testId, @Valid @RequestBody TestRequest req) {
        orgAccess.requireMember(labId);
        DiagnosticTest t = tests.findById(testId).filter(x -> x.getLaboratoryId().equals(labId))
                .orElseThrow(() -> ApiException.notFound("Test"));
        applyTest(t, req);
        return t;
    }

    @DeleteMapping("/laboratories/{labId}/tests/{testId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTest(@PathVariable UUID labId, @PathVariable UUID testId) {
        orgAccess.requireMember(labId);
        tests.findById(testId).filter(x -> x.getLaboratoryId().equals(labId)).ifPresent(tests::delete);
    }

    private static void applyTest(DiagnosticTest t, TestRequest r) {
        t.setName(r.name());
        t.setCategory(r.category());
        t.setDescription(r.description());
        t.setSampleType(r.sampleType());
        t.setPrice(r.price());
        t.setHomeCollection(r.homeCollection());
        t.setTurnaroundHours(r.turnaroundHours() == null ? 24 : r.turnaroundHours());
    }

    @PostMapping("/lab-bookings")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public LabBooking book(@Valid @RequestBody LabBookingRequest req) {
        UUID uid = auth.userId();
        Pet pet = pets.findById(req.petId()).filter(p -> p.getOwnerId().equals(uid))
                .orElseThrow(() -> ApiException.notFound("Pet"));
        DiagnosticTest test = tests.findById(req.testId()).orElseThrow(() -> ApiException.notFound("Test"));
        Organization lab = orgs.findById(test.getLaboratoryId())
                .filter(o -> o.getType() == OrgType.LABORATORY && o.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(() -> ApiException.notFound("Laboratory"));
        if (req.scheduledAt().isBefore(Instant.now())) throw ApiException.badRequest("Choose a future time");
        if (req.homeCollection() && !test.isHomeCollection()) throw ApiException.badRequest("Home collection is not available for this test");
        if (req.homeCollection() && (req.address() == null || req.address().isBlank())) {
            throw ApiException.badRequest("Address is required for home sample collection");
        }
        LabBooking b = new LabBooking();
        b.setPetId(pet.getId());
        b.setOwnerId(uid);
        b.setLaboratoryId(lab.getId());
        b.setTestId(test.getId());
        b.setPetName(pet.getName());
        b.setOwnerName(auth.name());
        b.setTestName(test.getName());
        b.setLaboratoryName(lab.getName());
        b.setScheduledAt(req.scheduledAt());
        b.setHomeCollection(req.homeCollection());
        b.setAddress(req.address());
        b.setStatus("BOOKED");
        b.setPrice(test.getPrice());
        bookings.save(b);
        notifications.notify(uid, "LAB", "Lab test booked", test.getName() + " for " + pet.getName() + " at " + lab.getName(),
                "/labs/bookings");
        return b;
    }

    @GetMapping("/lab-bookings")
    public List<LabBooking> list(@RequestParam(required = false) String scope,
                                 @RequestParam(required = false) UUID laboratoryId) {
        if ("lab".equals(scope)) {
            if (laboratoryId == null) throw ApiException.badRequest("laboratoryId is required");
            orgAccess.requireMember(laboratoryId);
            return bookings.findByLaboratoryIdOrderByScheduledAtDesc(laboratoryId);
        }
        return bookings.findByOwnerIdOrderByScheduledAtDesc(auth.userId());
    }

    @GetMapping("/lab-bookings/{id}")
    public LabBooking get(@PathVariable UUID id) {
        LabBooking b = bookings.findById(id).orElseThrow(() -> ApiException.notFound("Booking"));
        if (!b.getOwnerId().equals(auth.userId()) && !orgAccess.isMember(b.getLaboratoryId()) && !auth.isAdmin()) {
            throw ApiException.notFound("Booking");
        }
        return b;
    }

    @PutMapping("/lab-bookings/{id}/status")
    @Transactional
    public LabBooking updateStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest req) {
        LabBooking b = bookings.findById(id).orElseThrow(() -> ApiException.notFound("Booking"));
        boolean owner = b.getOwnerId().equals(auth.userId());
        if (owner && "CANCELLED".equals(req.status()) && Set.of("BOOKED", "CONFIRMED").contains(b.getStatus())) {
            b.setStatus("CANCELLED");
            return b;
        }
        orgAccess.requireMember(b.getLaboratoryId());
        if (!LAB_STATUSES.contains(req.status())) throw ApiException.badRequest("Invalid status");
        if ("COMPLETED".equals(b.getStatus()) || "CANCELLED".equals(b.getStatus())) {
            throw ApiException.badRequest("Booking is already " + b.getStatus());
        }
        b.setStatus(req.status());
        notifications.notify(b.getOwnerId(), "LAB", "Lab booking " + req.status().toLowerCase().replace('_', ' '),
                b.getTestName() + " for " + b.getPetName(), "/labs/bookings");
        return b;
    }

    @PostMapping("/lab-reports")
    @Transactional
    public LabBooking uploadReport(@Valid @RequestBody LabReportRequest req) {
        LabBooking b = bookings.findById(req.bookingId()).orElseThrow(() -> ApiException.notFound("Booking"));
        orgAccess.requireMember(b.getLaboratoryId());
        if ("CANCELLED".equals(b.getStatus())) throw ApiException.badRequest("Booking was cancelled");
        b.setStatus("COMPLETED");
        b.setReportSummary(req.summary());
        b.setReportUrl(req.reportUrl());
        MedicalRecord rec = new MedicalRecord();
        rec.setPetId(b.getPetId());
        rec.setRecordType("LAB_REPORT");
        rec.setTitle(b.getTestName() + " - " + b.getLaboratoryName());
        rec.setDescription(req.summary());
        rec.setRecordDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
        rec.setAttachmentUrl(req.reportUrl());
        rec.setCreatedBy(auth.userId());
        records.save(rec);
        notifications.notify(b.getOwnerId(), "LAB_REPORT", "Lab report ready",
                b.getTestName() + " report for " + b.getPetName() + " is in the health records.", "/pets/" + b.getPetId());
        return b;
    }

    @GetMapping("/laboratories/{labId}/summary")
    public Map<String, Object> summary(@PathVariable UUID labId) {
        orgAccess.requireMember(labId);
        var list = bookings.findByLaboratoryIdOrderByScheduledAtDesc(labId);
        return Map.of("total", list.size(),
                "pending", list.stream().filter(b -> Set.of("BOOKED", "CONFIRMED", "SAMPLE_COLLECTED").contains(b.getStatus())).count(),
                "completed", list.stream().filter(b -> "COMPLETED".equals(b.getStatus())).count());
    }
}
