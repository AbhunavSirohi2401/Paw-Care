package com.pawcare.pet;

import com.pawcare.appointment.AppointmentRepository;
import com.pawcare.common.ApiException;
import com.pawcare.laboratory.LabBookingRepository;
import com.pawcare.medicalrecord.MedicalRecord;
import com.pawcare.medicalrecord.MedicalRecordRepository;
import com.pawcare.medicalrecord.Prescription;
import com.pawcare.medicalrecord.PrescriptionRepository;
import com.pawcare.medicalrecord.VaccinationReminder;
import com.pawcare.medicalrecord.VaccinationReminderRepository;
import com.pawcare.pet.PetDtos.*;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PetController {
    private static final Set<String> REMINDER_STATUSES = Set.of("PENDING", "DONE", "DISMISSED");
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final PetRepository pets;
    private final PetAccess access;
    private final MedicalRecordRepository records;
    private final PrescriptionRepository prescriptions;
    private final VaccinationReminderRepository reminders;
    private final AppointmentRepository appointments;
    private final LabBookingRepository labBookings;
    private final AuthContext auth;

    @GetMapping("/pets")
    public List<Pet> myPets() {
        return pets.findByOwnerIdOrderByCreatedAtAsc(auth.userId());
    }

    @PostMapping("/pets")
    @ResponseStatus(HttpStatus.CREATED)
    public Pet create(@Valid @RequestBody PetRequest req) {
        if (pets.countByOwnerId(auth.userId()) >= 50) throw ApiException.badRequest("Pet limit reached");
        Pet p = new Pet();
        p.setOwnerId(auth.userId());
        apply(p, req);
        return pets.save(p);
    }

    @GetMapping("/pets/{petId}")
    public Pet get(@PathVariable UUID petId) {
        return access.requireRead(petId);
    }

    @PutMapping("/pets/{petId}")
    @Transactional
    public Pet update(@PathVariable UUID petId, @Valid @RequestBody PetRequest req) {
        Pet p = access.requireOwner(petId);
        apply(p, req);
        return p;
    }

    @DeleteMapping("/pets/{petId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID petId) {
        pets.delete(access.requireOwner(petId));
    }

    private static void apply(Pet p, PetRequest r) {
        p.setName(r.name().trim());
        p.setAnimalType(r.animalType());
        p.setBreed(r.breed());
        p.setGender(r.gender());
        p.setDateOfBirth(r.dateOfBirth());
        p.setWeightKg(r.weightKg());
        p.setColour(r.colour());
        p.setPhotoUrl(r.photoUrl());
        p.setMicrochipNumber(r.microchipNumber());
        p.setAllergies(r.allergies());
        p.setExistingConditions(r.existingConditions());
        p.setCurrentMedications(r.currentMedications());
    }

    // ---------- medical records ----------
    @GetMapping("/pets/{petId}/medical-records")
    public List<MedicalRecord> records(@PathVariable UUID petId) {
        access.requireRead(petId);
        return records.findByPetIdOrderByRecordDateDescCreatedAtDesc(petId);
    }

    @PostMapping("/pets/{petId}/medical-records")
    @ResponseStatus(HttpStatus.CREATED)
    public MedicalRecord addRecord(@PathVariable UUID petId, @Valid @RequestBody MedicalRecordRequest req) {
        Pet pet = access.requireRead(petId);
        var doctor = pet.getOwnerId().equals(auth.userId()) ? java.util.Optional.<com.pawcare.doctor.Doctor>empty()
                : access.careDoctor(pet);
        if (!pet.getOwnerId().equals(auth.userId()) && doctor.isEmpty()) throw ApiException.forbidden("Not allowed");
        MedicalRecord r = new MedicalRecord();
        r.setPetId(petId);
        r.setRecordType(req.recordType());
        r.setTitle(req.title());
        r.setDescription(req.description());
        r.setRecordDate(req.recordDate());
        r.setAttachmentUrl(req.attachmentUrl());
        r.setWeightKg(req.weightKg());
        r.setCreatedBy(auth.userId());
        doctor.ifPresent(d -> {
            r.setDoctorId(d.getId());
            r.setDoctorName(d.getFullName());
        });
        if (req.weightKg() != null && pet.getOwnerId().equals(auth.userId())) pet.setWeightKg(req.weightKg());
        return records.save(r);
    }

    @DeleteMapping("/pets/{petId}/medical-records/{recordId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRecord(@PathVariable UUID petId, @PathVariable UUID recordId) {
        access.requireOwner(petId);
        records.findById(recordId).filter(r -> r.getPetId().equals(petId) && r.getDoctorId() == null)
                .ifPresentOrElse(records::delete, () -> {
                    throw ApiException.badRequest("Doctor-issued records cannot be deleted");
                });
    }

    // ---------- prescriptions ----------
    @GetMapping("/pets/{petId}/prescriptions")
    public List<Prescription> petPrescriptions(@PathVariable UUID petId) {
        access.requireRead(petId);
        return prescriptions.findByPetIdOrderByIssuedDateDesc(petId);
    }

    @GetMapping("/prescriptions/mine")
    public List<Map<String, Object>> myPrescriptions() {
        var myPets = pets.findByOwnerIdOrderByCreatedAtAsc(auth.userId());
        Map<UUID, String> names = new java.util.HashMap<>();
        myPets.forEach(p -> names.put(p.getId(), p.getName()));
        LocalDate today = LocalDate.now(IST);
        return prescriptions.findByPetIdInOrderByIssuedDateDesc(names.keySet()).stream()
                .map(p -> Map.<String, Object>of("prescription", p, "petName", names.get(p.getPetId()),
                        "valid", p.isValidOn(today))).toList();
    }

    // ---------- reminders ----------
    @GetMapping("/pets/{petId}/reminders")
    public List<VaccinationReminder> reminders(@PathVariable UUID petId) {
        access.requireRead(petId);
        return reminders.findByPetIdOrderByDueDateAsc(petId);
    }

    @PostMapping("/pets/{petId}/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    public VaccinationReminder addReminder(@PathVariable UUID petId, @Valid @RequestBody ReminderRequest req) {
        Pet pet = access.requireRead(petId);
        if (!pet.getOwnerId().equals(auth.userId()) && access.careDoctor(pet).isEmpty()) throw ApiException.forbidden("Not allowed");
        VaccinationReminder r = new VaccinationReminder();
        r.setPetId(petId);
        r.setTitle(req.title());
        r.setReminderType(req.reminderType());
        r.setDueDate(req.dueDate());
        r.setNotes(req.notes());
        r.setCreatedBy(auth.userId());
        return reminders.save(r);
    }

    @PutMapping("/reminders/{id}/status")
    @Transactional
    public VaccinationReminder reminderStatus(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        VaccinationReminder r = reminders.findById(id).orElseThrow(() -> ApiException.notFound("Reminder"));
        access.requireOwner(r.getPetId());
        String status = body.get("status");
        if (!REMINDER_STATUSES.contains(status)) throw ApiException.badRequest("Invalid status");
        r.setStatus(status);
        return r;
    }

    @GetMapping("/reminders/upcoming")
    public List<Map<String, Object>> upcomingReminders() {
        var myPets = pets.findByOwnerIdOrderByCreatedAtAsc(auth.userId());
        Map<UUID, String> names = new java.util.HashMap<>();
        myPets.forEach(p -> names.put(p.getId(), p.getName()));
        return reminders.findByPetIdInAndStatusOrderByDueDateAsc(names.keySet(), "PENDING").stream()
                .map(r -> Map.<String, Object>of("reminder", r, "petName", names.get(r.getPetId()))).toList();
    }

    // ---------- health timeline ----------
    @GetMapping("/pets/{petId}/timeline")
    public List<TimelineEntry> timeline(@PathVariable UUID petId) {
        access.requireRead(petId);
        List<TimelineEntry> out = new ArrayList<>();
        records.findByPetIdOrderByRecordDateDescCreatedAtDesc(petId).forEach(r -> out.add(new TimelineEntry(
                r.getRecordType(), r.getTitle(), r.getDoctorName() == null ? null : "Dr. " + r.getDoctorName(),
                r.getRecordDate(), null, null, r.getId())));
        prescriptions.findByPetIdOrderByIssuedDateDesc(petId).forEach(p -> out.add(new TimelineEntry(
                "PRESCRIPTION", p.getItems().size() + " medicine(s) prescribed", "Dr. " + p.getDoctorName(),
                p.getIssuedDate(), null, p.isValidOn(LocalDate.now(IST)) ? "VALID" : "EXPIRED", p.getId())));
        reminders.findByPetIdOrderByDueDateAsc(petId).forEach(r -> out.add(new TimelineEntry(
                r.getReminderType(), r.getTitle(), "Reminder", r.getDueDate(), null, r.getStatus(), r.getId())));
        appointments.findByPetIdOrderByStartTimeDesc(petId).forEach(a -> out.add(new TimelineEntry(
                "APPOINTMENT", a.getConsultationType().replace('_', ' ') + " with Dr. " + a.getDoctorName(), a.getReason(),
                a.getStartTime().atZone(IST).toLocalDate(), a.getStartTime(), a.getStatus(), a.getId())));
        labBookings.findByPetIdOrderByScheduledAtDesc(petId).forEach(b -> out.add(new TimelineEntry(
                "LAB_TEST", b.getTestName(), b.getLaboratoryName(), b.getScheduledAt().atZone(IST).toLocalDate(),
                b.getScheduledAt(), b.getStatus(), b.getId())));
        out.sort(Comparator.comparing(TimelineEntry::date).reversed());
        return out;
    }
}
