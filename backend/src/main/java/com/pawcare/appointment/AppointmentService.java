package com.pawcare.appointment;

import com.pawcare.appointment.AppointmentDtos.*;
import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.doctor.Doctor;
import com.pawcare.doctor.DoctorRepository;
import com.pawcare.identity.UserRepository;
import com.pawcare.medicalrecord.MedicalRecord;
import com.pawcare.medicalrecord.MedicalRecordRepository;
import com.pawcare.medicalrecord.Prescription;
import com.pawcare.medicalrecord.PrescriptionItem;
import com.pawcare.medicalrecord.PrescriptionRepository;
import com.pawcare.medicalrecord.VaccinationReminder;
import com.pawcare.medicalrecord.VaccinationReminderRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.OrgAccess;
import com.pawcare.pet.Pet;
import com.pawcare.pet.PetRepository;
import com.pawcare.review.Review;
import com.pawcare.review.ReviewRepository;
import com.pawcare.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a");

    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;
    private final PetRepository pets;
    private final UserRepository users;
    private final SlotService slots;
    private final MedicalRecordRepository records;
    private final PrescriptionRepository prescriptions;
    private final VaccinationReminderRepository reminders;
    private final ReviewRepository reviews;
    private final NotificationService notifications;
    private final OrgAccess orgAccess;
    private final AuthContext auth;
    private final AuditService audit;

    @Transactional
    public Appointment book(BookRequest req) {
        UUID uid = auth.userId();
        Pet pet = pets.findById(req.petId()).filter(p -> p.getOwnerId().equals(uid))
                .orElseThrow(() -> ApiException.notFound("Pet"));
        Doctor doctor = doctors.findById(req.doctorId())
                .filter(d -> d.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(() -> ApiException.notFound("Doctor"));
        if (doctor.getUserId().equals(uid)) throw ApiException.badRequest("You cannot book an appointment with yourself");
        if (!doctor.getConsultationTypes().contains(req.consultationType())) {
            throw ApiException.badRequest("This doctor does not offer " + req.consultationType());
        }
        SlotService.Slot slot = slots.requireSlot(doctor, req.startTime(), req.consultationType());

        Appointment a = new Appointment();
        a.setPetId(pet.getId());
        a.setOwnerId(uid);
        a.setDoctorId(doctor.getId());
        a.setHospitalId(doctor.getHospitalId());
        a.setPetName(pet.getName());
        a.setOwnerName(auth.name());
        a.setDoctorName(doctor.getFullName());
        a.setConsultationType(req.consultationType());
        a.setStartTime(slot.start());
        a.setEndTime(slot.end());
        a.setStatus("PENDING");
        a.setReason(req.reason());
        a.setFee(slot.fee());
        a.setPaymentStatus("PAY_AT_CLINIC");
        // saveAndFlush so the database exclusion constraint rejects a concurrent double booking right here (HTTP 409).
        appointments.saveAndFlush(a);

        String when = slot.start().atZone(slots.zone()).format(FMT);
        notifications.notify(uid, "APPOINTMENT", "Appointment requested",
                pet.getName() + " with Dr. " + doctor.getFullName() + " on " + when + ". Awaiting doctor confirmation.",
                "/appointments");
        notifications.notify(doctor.getUserId(), "APPOINTMENT", "New appointment request",
                pet.getName() + " (" + pet.getAnimalType() + ") on " + when, "/doctor/appointments");
        return a;
    }

    public List<Appointment> list(String scope, UUID organizationId) {
        UUID uid = auth.userId();
        return switch (scope == null ? "owner" : scope) {
            case "doctor" -> doctors.findByUserId(uid).map(d -> appointments.findByDoctorIdOrderByStartTimeDesc(d.getId()))
                    .orElse(List.of());
            case "hospital" -> {
                if (organizationId == null) throw ApiException.badRequest("organizationId is required");
                orgAccess.requireMember(organizationId);
                yield appointments.findByHospitalIdOrderByStartTimeDesc(organizationId);
            }
            default -> appointments.findByOwnerIdOrderByStartTimeDesc(uid);
        };
    }

    public Appointment get(UUID id) {
        Appointment a = find(id);
        if (!isOwner(a) && !isProvider(a) && !auth.isAdmin()) throw ApiException.notFound("Appointment");
        return a;
    }

    @Transactional
    public Appointment confirm(UUID id) {
        Appointment a = find(id);
        requireVerifiedProvider(a);
        requireStatus(a, Set.of("PENDING", "RESCHEDULED"));
        a.setStatus("CONFIRMED");
        notifications.notify(a.getOwnerId(), "APPOINTMENT", "Appointment confirmed",
                a.getPetName() + " with Dr. " + a.getDoctorName() + " on " + when(a), "/appointments");
        return a;
    }

    @Transactional
    public Appointment reject(UUID id, String reason) {
        Appointment a = find(id);
        requireVerifiedProvider(a);
        requireStatus(a, Set.of("PENDING", "RESCHEDULED"));
        a.setStatus("REJECTED");
        a.setCancelReason(reason);
        notifications.notify(a.getOwnerId(), "APPOINTMENT", "Appointment declined",
                "Dr. " + a.getDoctorName() + " could not take the " + when(a) + " slot. " + (reason == null ? "" : reason),
                "/appointments");
        return a;
    }

    @Transactional
    public Appointment cancel(UUID id, String reason) {
        Appointment a = find(id);
        boolean owner = isOwner(a);
        if (!owner && !isProvider(a) && !auth.isAdmin()) throw ApiException.notFound("Appointment");
        if (!a.isActive()) throw ApiException.badRequest("Only upcoming appointments can be cancelled");
        a.setStatus("CANCELLED");
        a.setCancelReason(reason);
        if ("PAID".equals(a.getPaymentStatus())) a.setPaymentStatus("REFUND_PENDING");
        UUID notifyUser = owner ? doctors.findById(a.getDoctorId()).map(Doctor::getUserId).orElse(null) : a.getOwnerId();
        if (notifyUser != null) {
            notifications.notify(notifyUser, "APPOINTMENT", "Appointment cancelled",
                    a.getPetName() + " on " + when(a) + " was cancelled" + (reason == null ? "" : ": " + reason),
                    owner ? "/doctor/appointments" : "/appointments");
        }
        return a;
    }

    @Transactional
    public Appointment reschedule(UUID id, RescheduleRequest req) {
        Appointment a = find(id);
        boolean owner = isOwner(a);
        if (!owner && !isProvider(a)) throw ApiException.notFound("Appointment");
        if (!a.isActive()) throw ApiException.badRequest("Only upcoming appointments can be rescheduled");
        Doctor doctor = doctors.findById(a.getDoctorId()).orElseThrow();
        SlotService.Slot slot = slots.requireSlot(doctor, req.startTime(), a.getConsultationType());
        a.setStartTime(slot.start());
        a.setEndTime(slot.end());
        a.setStatus("RESCHEDULED");
        a.setReminderSent(false);
        appointments.saveAndFlush(a);
        UUID notifyUser = owner ? doctor.getUserId() : a.getOwnerId();
        notifications.notify(notifyUser, "APPOINTMENT", "Appointment rescheduled",
                a.getPetName() + " moved to " + when(a), owner ? "/doctor/appointments" : "/appointments");
        return a;
    }

    @Transactional
    public Appointment complete(UUID id, CompleteRequest req) {
        Appointment a = find(id);
        Doctor doctor = requireTreatingDoctor(a);
        requireStatus(a, Set.of("CONFIRMED", "RESCHEDULED"));
        a.setStatus("COMPLETED");
        a.setDoctorNotes(req.notes());
        LocalDate today = LocalDate.now(slots.zone());

        MedicalRecord rec = new MedicalRecord();
        rec.setPetId(a.getPetId());
        rec.setRecordType("CONSULTATION");
        rec.setTitle(req.diagnosis() == null || req.diagnosis().isBlank() ? "Consultation" : req.diagnosis());
        rec.setDescription(req.notes() + (req.recommendedLabTests() == null || req.recommendedLabTests().isBlank()
                ? "" : "\n\nRecommended lab tests: " + req.recommendedLabTests()));
        rec.setRecordDate(today);
        rec.setDoctorId(doctor.getId());
        rec.setDoctorName(doctor.getFullName());
        rec.setAppointmentId(a.getId());
        rec.setCreatedBy(auth.userId());
        records.save(rec);

        if (req.prescriptionItems() != null && !req.prescriptionItems().isEmpty()) {
            Prescription p = new Prescription();
            p.setPetId(a.getPetId());
            p.setDoctorId(doctor.getId());
            p.setDoctorName(doctor.getFullName());
            p.setAppointmentId(a.getId());
            p.setNotes(req.diagnosis());
            p.setIssuedDate(today);
            p.setValidUntil(today.plusDays(req.prescriptionValidDays() == null ? 30 : req.prescriptionValidDays()));
            req.prescriptionItems().forEach(i -> {
                PrescriptionItem item = new PrescriptionItem();
                item.setMedicineName(i.medicineName());
                item.setDosage(i.dosage());
                item.setFrequency(i.frequency());
                item.setDuration(i.duration());
                item.setInstructions(i.instructions());
                p.getItems().add(item);
            });
            prescriptions.save(p);
            audit.log("PRESCRIPTION_CREATED", "Prescription", p.getId(), "pet=" + a.getPetId());
            notifications.notify(a.getOwnerId(), "PRESCRIPTION", "Prescription available",
                    "Dr. " + doctor.getFullName() + " issued a prescription for " + a.getPetName(), "/pets/" + a.getPetId());
        }
        if (req.reminders() != null) {
            req.reminders().forEach(r -> {
                VaccinationReminder vr = new VaccinationReminder();
                vr.setPetId(a.getPetId());
                vr.setTitle(r.title());
                vr.setReminderType(r.reminderType());
                vr.setDueDate(r.dueDate());
                vr.setNotes(r.notes());
                vr.setCreatedBy(auth.userId());
                reminders.save(vr);
            });
        }
        notifications.notify(a.getOwnerId(), "APPOINTMENT", "Consultation completed",
                "Notes from Dr. " + doctor.getFullName() + " are in " + a.getPetName() + "'s health records.",
                "/pets/" + a.getPetId());
        return a;
    }

    @Transactional
    public Appointment noShow(UUID id) {
        Appointment a = find(id);
        requireTreatingDoctor(a);
        requireStatus(a, Set.of("CONFIRMED", "RESCHEDULED"));
        a.setStatus("NO_SHOW");
        return a;
    }

    @Transactional
    public Review review(UUID id, ReviewRequest req) {
        Appointment a = find(id);
        if (!isOwner(a)) throw ApiException.notFound("Appointment");
        if (!"COMPLETED".equals(a.getStatus())) throw ApiException.badRequest("You can review only completed appointments");
        if (a.isReviewed()) throw ApiException.conflict("You already reviewed this appointment");
        Review r = new Review();
        r.setTargetType("DOCTOR");
        r.setTargetId(a.getDoctorId());
        r.setAppointmentId(a.getId());
        r.setAuthorId(a.getOwnerId());
        r.setAuthorName(a.getOwnerName());
        r.setRating(req.rating());
        r.setComment(req.comment());
        reviews.saveAndFlush(r);
        a.setReviewed(true);
        doctors.findById(a.getDoctorId()).ifPresent(d -> {
            d.setRating(BigDecimal.valueOf(reviews.averageFor("DOCTOR", d.getId())).setScale(2, RoundingMode.HALF_UP));
            d.setRatingCount((int) reviews.countByTargetTypeAndTargetId("DOCTOR", d.getId()));
        });
        return r;
    }

    // ---------- helpers ----------
    private Appointment find(UUID id) {
        return appointments.findById(id).orElseThrow(() -> ApiException.notFound("Appointment"));
    }

    private boolean isOwner(Appointment a) {
        return auth.userIdIfPresent().map(u -> u.equals(a.getOwnerId())).orElse(false);
    }

    private boolean isProvider(Appointment a) {
        UUID uid = auth.userId();
        boolean doctor = doctors.findById(a.getDoctorId()).map(d -> d.getUserId().equals(uid)).orElse(false);
        return doctor || (a.getHospitalId() != null && orgAccess.isMember(a.getHospitalId()));
    }

    private void requireVerifiedProvider(Appointment a) {
        Doctor d = doctors.findById(a.getDoctorId()).orElseThrow();
        if (d.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw ApiException.forbidden("Doctor profile must be verified before accepting appointments");
        }
        if (!isProvider(a) && !auth.isAdmin()) throw ApiException.notFound("Appointment");
    }

    private Doctor requireTreatingDoctor(Appointment a) {
        Doctor d = doctors.findById(a.getDoctorId()).orElseThrow();
        if (!d.getUserId().equals(auth.userId())) throw ApiException.forbidden("Only the treating doctor can do this");
        if (d.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw ApiException.forbidden("Doctor profile must be verified");
        }
        return d;
    }

    private static void requireStatus(Appointment a, Set<String> allowed) {
        if (!allowed.contains(a.getStatus())) {
            throw ApiException.badRequest("Appointment is " + a.getStatus() + " and cannot be changed this way");
        }
    }

    private String when(Appointment a) {
        return a.getStartTime().atZone(slots.zone()).format(FMT);
    }
}
