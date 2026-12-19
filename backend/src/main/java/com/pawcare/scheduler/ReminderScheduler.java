package com.pawcare.scheduler;

import com.pawcare.appointment.AppointmentRepository;
import com.pawcare.config.AppProperties;
import com.pawcare.marketplace.ListingRepository;
import com.pawcare.medicalrecord.VaccinationReminderRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.pet.PetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Background jobs: vaccination / follow-up reminders, appointment reminders and listing expiry. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderScheduler {
    private final VaccinationReminderRepository reminders;
    private final AppointmentRepository appointments;
    private final ListingRepository listings;
    private final PetRepository pets;
    private final NotificationService notifications;
    private final AppProperties props;

    @Scheduled(cron = "0 0 * * * *", zone = "${pawcare.timezone:Asia/Kolkata}")
    @Transactional
    public void healthReminders() {
        LocalDate horizon = LocalDate.now(ZoneId.of(props.timezone())).plusDays(3);
        var due = reminders.findByStatusAndNotifiedFalseAndDueDateLessThanEqual("PENDING", horizon);
        due.forEach(r -> pets.findById(r.getPetId()).ifPresent(p -> {
            notifications.notify(p.getOwnerId(), "VACCINATION_REMINDER", "Upcoming: " + r.getTitle(),
                    p.getName() + " is due on " + r.getDueDate(), "/pets/" + p.getId());
            r.setNotified(true);
        }));
        if (!due.isEmpty()) log.info("Sent {} health reminders", due.size());
    }

    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void appointmentReminders() {
        Instant now = Instant.now();
        var fmt = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a").withZone(ZoneId.of(props.timezone()));
        appointments.findDueForReminder(now, now.plus(Duration.ofHours(24))).forEach(a -> {
            notifications.notify(a.getOwnerId(), "APPOINTMENT_REMINDER", "Appointment reminder",
                    a.getPetName() + " with Dr. " + a.getDoctorName() + " on " + fmt.format(a.getStartTime()), "/appointments");
            a.setReminderSent(true);
        });
    }

    @Scheduled(cron = "0 15 2 * * *", zone = "${pawcare.timezone:Asia/Kolkata}")
    @Transactional
    public void expireListings() {
        int n = listings.expireOld(LocalDate.now(ZoneId.of(props.timezone())));
        if (n > 0) log.info("Expired {} marketplace listings", n);
    }
}
