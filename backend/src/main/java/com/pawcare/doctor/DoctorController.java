package com.pawcare.doctor;

import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.common.PageResponse;
import com.pawcare.common.Strings;
import com.pawcare.doctor.DoctorDtos.*;
import com.pawcare.identity.User;
import com.pawcare.identity.UserRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.OrgAccess;
import com.pawcare.organization.Organization;
import com.pawcare.organization.OrganizationDtos.AddDoctorRequest;
import com.pawcare.organization.OrganizationRepository;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DoctorController {
    private final DoctorRepository doctors;
    private final DoctorAvailabilityRepository availability;
    private final DoctorBlockedDateRepository blocked;
    private final OrganizationRepository orgs;
    private final UserRepository users;
    private final OrgAccess orgAccess;
    private final AuthContext auth;
    private final AuditService audit;
    private final NotificationService notifications;

    @GetMapping("/doctors")
    public PageResponse<DoctorCard> search(@RequestParam(required = false) String city,
                                           @RequestParam(required = false) String specialization,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(required = false) String consultationType,
                                           @RequestParam(required = false) UUID hospitalId,
                                           @RequestParam(required = false) String language,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "50") int size) {
        var result = doctors.searchPublic(Strings.like(city), Strings.like(specialization), Strings.like(q), hospitalId,
                PageRequest.of(page, Math.min(size, 100)));
        var list = result.getContent().stream()
                .filter(d -> Strings.isBlank(consultationType) || d.getConsultationTypes().contains(consultationType))
                .filter(d -> Strings.isBlank(language) || d.getLanguages().stream().anyMatch(l -> l.equalsIgnoreCase(language)))
                .toList();
        return new PageResponse<>(toCards(list), result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages());
    }

    private List<DoctorCard> toCards(List<Doctor> list) {
        Map<UUID, String> names = orgs.findAllById(list.stream().map(Doctor::getHospitalId).filter(java.util.Objects::nonNull)
                .distinct().toList()).stream().collect(Collectors.toMap(Organization::getId, Organization::getName));
        return list.stream().map(d -> new DoctorCard(d, d.getHospitalId() == null ? null : names.get(d.getHospitalId()))).toList();
    }

    @GetMapping("/doctors/{id}")
    public DoctorCard get(@PathVariable String id) {
        Doctor d = "me".equals(id) ? myProfile() : doctors.findById(UUID.fromString(id))
                .orElseThrow(() -> ApiException.notFound("Doctor"));
        boolean self = auth.userIdIfPresent().map(u -> u.equals(d.getUserId())).orElse(false);
        if (d.getVerificationStatus() != VerificationStatus.VERIFIED && !self && !auth.isAdmin()) {
            throw ApiException.notFound("Doctor");
        }
        return toCards(List.of(d)).getFirst();
    }

    private Doctor myProfile() {
        return doctors.findByUserId(auth.userId()).orElseThrow(() -> ApiException.notFound("Doctor profile"));
    }

    @PostMapping("/doctors")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Doctor create(@Valid @RequestBody DoctorProfileRequest req) {
        auth.requireRole(Role.DOCTOR);
        UUID uid = auth.userId();
        if (doctors.findByUserId(uid).isPresent()) throw ApiException.conflict("Doctor profile already exists");
        User u = users.findById(uid).orElseThrow();
        Doctor d = new Doctor();
        d.setUserId(uid);
        d.setEmail(u.getEmail());
        apply(d, req);
        d.setVerificationStatus(VerificationStatus.PENDING);
        doctors.save(d);
        audit.log("DOCTOR_PROFILE_SUBMITTED", "Doctor", d.getId(), d.getRegistrationNumber());
        notifications.notifyAll(users.findIdsByRole(Role.ADMIN), "VERIFICATION", "Doctor awaiting verification",
                d.getFullName() + " (" + d.getRegistrationNumber() + ") submitted a profile.", "/admin");
        return d;
    }

    @PutMapping("/doctors/me")
    @Transactional
    public Doctor update(@Valid @RequestBody DoctorProfileRequest req) {
        Doctor d = myProfile();
        boolean regChanged = !req.registrationNumber().equals(d.getRegistrationNumber());
        apply(d, req);
        if (regChanged && d.getVerificationStatus() == VerificationStatus.VERIFIED) {
            d.setVerificationStatus(VerificationStatus.PENDING);
            d.setVerificationNotes("Registration number changed - re-verification required");
        }
        return d;
    }

    private void apply(Doctor d, DoctorProfileRequest r) {
        d.setFullName(r.fullName().trim());
        d.setQualification(r.qualification());
        d.setRegistrationNumber(r.registrationNumber().trim());
        d.setSpecialization(r.specialization());
        d.setExperienceYears(r.experienceYears());
        d.setBio(r.bio());
        d.setPhotoUrl(r.photoUrl());
        if (r.hospitalId() != null && !r.hospitalId().equals(d.getHospitalId())) {
            orgs.findById(r.hospitalId()).orElseThrow(() -> ApiException.notFound("Hospital"));
        }
        d.setHospitalId(r.hospitalId());
        d.setCity(r.city());
        d.setState(r.state());
        d.setPhone(r.phone());
        d.setLanguages(r.languages() == null ? new ArrayList<>() : new ArrayList<>(r.languages()));
        d.setConsultationTypes(new ArrayList<>(r.consultationTypes()));
        d.setServiceAreas(r.serviceAreas() == null ? new ArrayList<>() : new ArrayList<>(r.serviceAreas()));
        d.setClinicFee(r.clinicFee());
        d.setHomeVisitFee(r.homeVisitFee() == null ? r.clinicFee() : r.homeVisitFee());
        d.setOnlineFee(r.onlineFee() == null ? r.clinicFee() : r.onlineFee());
        d.setSlotMinutes(r.slotMinutes() == 0 ? 30 : r.slotMinutes());
    }

    // ---------- availability ----------
    @GetMapping("/doctors/{id}/availability")
    public Map<String, Object> getAvailability(@PathVariable UUID id) {
        return Map.of("rules", availability.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(id),
                "blockedDates", blocked.findByDoctorIdAndBlockedDateGreaterThanEqualOrderByBlockedDateAsc(id, LocalDate.now()));
    }

    @PostMapping("/doctors/{id}/availability")
    @Transactional
    public List<DoctorAvailability> setAvailability(@PathVariable UUID id, @Valid @RequestBody AvailabilityRequest req) {
        Doctor d = requireManageDoctor(id);
        for (AvailabilityRule r : req.rules()) {
            if (!r.endTime().isAfter(r.startTime())) throw ApiException.badRequest("End time must be after start time");
            if (!d.getConsultationTypes().contains(r.consultationType())) {
                throw ApiException.badRequest("Enable " + r.consultationType() + " in your profile before adding hours for it");
            }
        }
        var rules = req.rules();
        for (int i = 0; i < rules.size(); i++) {
            for (int j = i + 1; j < rules.size(); j++) {
                var a = rules.get(i);
                var b = rules.get(j);
                if (a.dayOfWeek().equals(b.dayOfWeek()) && a.startTime().isBefore(b.endTime()) && b.startTime().isBefore(a.endTime())) {
                    throw ApiException.badRequest("Overlapping hours on " + a.dayOfWeek());
                }
            }
        }
        availability.deleteByDoctorId(d.getId());
        availability.flush();
        return availability.saveAll(rules.stream().map(r -> {
            DoctorAvailability a = new DoctorAvailability();
            a.setDoctorId(d.getId());
            a.setDayOfWeek(r.dayOfWeek());
            a.setStartTime(r.startTime());
            a.setEndTime(r.endTime());
            a.setConsultationType(r.consultationType());
            return a;
        }).toList());
    }

    @PostMapping("/doctors/{id}/blocked-dates")
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorBlockedDate block(@PathVariable UUID id, @Valid @RequestBody BlockDateRequest req) {
        Doctor d = requireManageDoctor(id);
        if (req.date().isBefore(LocalDate.now())) throw ApiException.badRequest("Cannot block a past date");
        if (blocked.existsByDoctorIdAndBlockedDate(d.getId(), req.date())) throw ApiException.conflict("Date already blocked");
        DoctorBlockedDate b = new DoctorBlockedDate();
        b.setDoctorId(d.getId());
        b.setBlockedDate(req.date());
        b.setReason(req.reason());
        return blocked.save(b);
    }

    @DeleteMapping("/doctors/{id}/blocked-dates/{blockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@PathVariable UUID id, @PathVariable UUID blockId) {
        Doctor d = requireManageDoctor(id);
        blocked.findById(blockId).filter(b -> b.getDoctorId().equals(d.getId())).ifPresent(blocked::delete);
    }

    /** The doctor themself, an admin, or a member of the doctor's hospital may manage the schedule. */
    private Doctor requireManageDoctor(UUID doctorId) {
        Doctor d = doctors.findById(doctorId).orElseThrow(() -> ApiException.notFound("Doctor"));
        boolean self = auth.userIdIfPresent().map(u -> u.equals(d.getUserId())).orElse(false);
        boolean hospitalAdmin = d.getHospitalId() != null && orgAccess.isMember(d.getHospitalId());
        if (!self && !hospitalAdmin && !auth.isAdmin()) throw ApiException.forbidden("You cannot manage this doctor's schedule");
        return d;
    }

    // ---------- hospital association ----------
    @GetMapping("/organizations/{orgId}/doctors")
    public List<DoctorCard> hospitalDoctors(@PathVariable UUID orgId) {
        List<Doctor> list = orgAccess.isMember(orgId) || auth.isAdmin()
                ? doctors.findByHospitalId(orgId)
                : doctors.findByHospitalIdAndVerificationStatus(orgId, VerificationStatus.VERIFIED);
        return toCards(list);
    }

    @PostMapping("/organizations/{orgId}/doctors")
    @Transactional
    public Doctor addDoctorToHospital(@PathVariable UUID orgId, @Valid @RequestBody AddDoctorRequest req) {
        orgAccess.requireMember(orgId);
        Doctor d = doctors.findByEmailIgnoreCase(req.doctorEmail())
                .orElseThrow(() -> ApiException.notFound("Doctor profile with that email"));
        d.setHospitalId(orgId);
        audit.log("HOSPITAL_DOCTOR_ADDED", "Organization", orgId, d.getId().toString());
        notifications.notify(d.getUserId(), "HOSPITAL", "Added to a hospital",
                "You were added to " + orgs.findById(orgId).map(Organization::getName).orElse("a hospital"), "/doctor/profile");
        return d;
    }

    @DeleteMapping("/organizations/{orgId}/doctors/{doctorId}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDoctorFromHospital(@PathVariable UUID orgId, @PathVariable UUID doctorId) {
        orgAccess.requireMember(orgId);
        doctors.findById(doctorId).filter(d -> orgId.equals(d.getHospitalId())).ifPresent(d -> d.setHospitalId(null));
    }
}
