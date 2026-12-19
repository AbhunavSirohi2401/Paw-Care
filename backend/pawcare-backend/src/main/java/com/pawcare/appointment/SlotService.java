package com.pawcare.appointment;

import com.pawcare.common.ApiException;
import com.pawcare.config.AppProperties;
import com.pawcare.doctor.Doctor;
import com.pawcare.doctor.DoctorAvailability;
import com.pawcare.doctor.DoctorAvailabilityRepository;
import com.pawcare.doctor.DoctorBlockedDateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Generates bookable slots from a doctor's weekly rules, minus blocked dates, past times and existing bookings. */
@Service
@RequiredArgsConstructor
public class SlotService {
    public record Slot(Instant start, Instant end, String consultationType, BigDecimal fee, String label) {}

    private final DoctorAvailabilityRepository availability;
    private final DoctorBlockedDateRepository blocked;
    private final AppointmentRepository appointments;
    private final AppProperties props;

    public ZoneId zone() {
        return ZoneId.of(props.timezone());
    }

    public List<Slot> availableSlots(Doctor doctor, LocalDate date, String consultationType) {
        if (date.isAfter(LocalDate.now(zone()).plusDays(90))) throw ApiException.badRequest("Bookings open 90 days ahead");
        if (blocked.existsByDoctorIdAndBlockedDate(doctor.getId(), date)) return List.of();
        ZoneId zone = zone();
        Instant earliest = Instant.now().plus(Duration.ofMinutes(30));
        Instant dayStart = date.atStartOfDay(zone).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant();
        var booked = appointments.findActiveOverlapping(doctor.getId(), dayStart, dayEnd);

        List<Slot> slots = new ArrayList<>();
        Duration len = Duration.ofMinutes(doctor.getSlotMinutes());
        for (DoctorAvailability rule : availability.findByDoctorIdAndDayOfWeek(doctor.getId(), date.getDayOfWeek().name())) {
            if (consultationType != null && !consultationType.equals(rule.getConsultationType())) continue;
            LocalTime t = rule.getStartTime();
            while (!t.plus(len).isAfter(rule.getEndTime()) && t.plus(len).isAfter(t)) {
                Instant s = date.atTime(t).atZone(zone).toInstant();
                Instant e = s.plus(len);
                boolean taken = booked.stream().anyMatch(a -> a.getStartTime().isBefore(e) && a.getEndTime().isAfter(s));
                if (!taken && s.isAfter(earliest)) {
                    slots.add(new Slot(s, e, rule.getConsultationType(), doctor.feeFor(rule.getConsultationType()),
                            t.toString()));
                }
                t = t.plus(len);
            }
        }
        slots.sort(Comparator.comparing(Slot::start));
        return slots;
    }

    /** Validates that the requested start matches a currently free generated slot. */
    public Slot requireSlot(Doctor doctor, Instant start, String consultationType) {
        LocalDate date = start.atZone(zone()).toLocalDate();
        return availableSlots(doctor, date, consultationType).stream()
                .filter(s -> s.start().equals(start))
                .findFirst()
                .orElseThrow(() -> ApiException.conflict("That slot is no longer available. Please choose another time."));
    }
}
