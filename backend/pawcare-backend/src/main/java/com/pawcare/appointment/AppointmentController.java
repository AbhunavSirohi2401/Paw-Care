package com.pawcare.appointment;

import com.pawcare.appointment.AppointmentDtos.*;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.doctor.DoctorRepository;
import com.pawcare.review.Review;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {
    private final AppointmentService service;
    private final SlotService slotService;
    private final DoctorRepository doctors;

    @GetMapping("/available-slots")
    public List<SlotService.Slot> slots(@RequestParam UUID doctorId, @RequestParam LocalDate date,
                                        @RequestParam(required = false) String consultationType) {
        var doctor = doctors.findById(doctorId).filter(d -> d.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(() -> ApiException.notFound("Doctor"));
        return slotService.availableSlots(doctor, date, consultationType);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Appointment book(@Valid @RequestBody BookRequest req) {
        return service.book(req);
    }

    @GetMapping
    public List<Appointment> list(@RequestParam(required = false) String scope,
                                  @RequestParam(required = false) UUID organizationId) {
        return service.list(scope, organizationId);
    }

    @GetMapping("/{id}")
    public Appointment get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PutMapping("/{id}/confirm")
    public Appointment confirm(@PathVariable UUID id) {
        return service.confirm(id);
    }

    @PutMapping("/{id}/reject")
    public Appointment reject(@PathVariable UUID id, @Valid @RequestBody(required = false) ReasonRequest req) {
        return service.reject(id, req == null ? null : req.reason());
    }

    @PutMapping("/{id}/cancel")
    public Appointment cancel(@PathVariable UUID id, @Valid @RequestBody(required = false) ReasonRequest req) {
        return service.cancel(id, req == null ? null : req.reason());
    }

    @PutMapping("/{id}/reschedule")
    public Appointment reschedule(@PathVariable UUID id, @Valid @RequestBody RescheduleRequest req) {
        return service.reschedule(id, req);
    }

    @PutMapping("/{id}/complete")
    public Appointment complete(@PathVariable UUID id, @Valid @RequestBody CompleteRequest req) {
        return service.complete(id, req);
    }

    @PutMapping("/{id}/no-show")
    public Appointment noShow(@PathVariable UUID id) {
        return service.noShow(id);
    }

    @PostMapping("/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public Review review(@PathVariable UUID id, @Valid @RequestBody ReviewRequest req) {
        return service.review(id, req);
    }
}
