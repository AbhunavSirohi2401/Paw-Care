package com.pawcare.seed;

import com.pawcare.adoption.*;
import com.pawcare.appointment.Appointment;
import com.pawcare.appointment.AppointmentRepository;
import com.pawcare.common.Enums.OrgType;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.community.*;
import com.pawcare.config.AppProperties;
import com.pawcare.disease.*;
import com.pawcare.doctor.*;
import com.pawcare.identity.User;
import com.pawcare.identity.UserRepository;
import com.pawcare.knowledge.Article;
import com.pawcare.knowledge.ArticleRepository;
import com.pawcare.laboratory.DiagnosticTest;
import com.pawcare.laboratory.DiagnosticTestRepository;
import com.pawcare.marketplace.Listing;
import com.pawcare.marketplace.ListingRepository;
import com.pawcare.medicalrecord.*;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.*;
import com.pawcare.pet.Pet;
import com.pawcare.pet.PetRepository;
import com.pawcare.pharmacy.Medicine;
import com.pawcare.pharmacy.MedicineRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/**
 * Seeds a realistic demo data set on an empty database (SEED_DEMO_DATA=true). All demo accounts share the
 * password from DEMO_PASSWORD. Disease alerts created here are clearly labelled as demo data.
 */
@Slf4j
@Component
@org.springframework.core.annotation.Order(1)
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {
    private final AppProperties props;
    private final PasswordEncoder encoder;
    private final UserRepository users;
    private final OrganizationRepository orgs;
    private final OrganizationMemberRepository orgMembers;
    private final OrgServiceRepository orgServices;
    private final DoctorRepository doctors;
    private final DoctorAvailabilityRepository availability;
    private final PetRepository pets;
    private final AppointmentRepository appointments;
    private final MedicalRecordRepository records;
    private final PrescriptionRepository prescriptions;
    private final VaccinationReminderRepository reminders;
    private final DiagnosticTestRepository tests;
    private final MedicineRepository medicines;
    private final ListingRepository listings;
    private final AdoptionListingRepository adoptionListings;
    private final LostFoundRepository lostFound;
    private final DiseaseReportRepository diseaseReports;
    private final DiseaseAlertRepository diseaseAlerts;
    private final CommunityRepository communities;
    private final CommunityMemberRepository communityMembers;
    private final CommunityPostRepository posts;
    private final ArticleRepository articles;
    private final NotificationService notifications;

    @Value("${DEMO_PASSWORD:PawCare@123}")
    private String demoPassword;

    private String hash;
    private final ZoneId ist = ZoneId.of("Asia/Kolkata");

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.demoMode() || users.count() > 0) return;
        log.info("Seeding PawCare demo data ...");
        hash = encoder.encode(demoPassword);

        User admin = user("Platform Admin", "admin@pawcare.demo", "New Delhi", "Delhi", Role.ADMIN, Role.PET_OWNER);
        User alertsMgr = user("Dr. Meera Iyer (Disease Desk)", "alerts@pawcare.demo", "Bengaluru", "Karnataka", Role.DISEASE_MANAGER, Role.PET_OWNER);
        User priya = user("Priya Sharma", "owner@pawcare.demo", "Gurugram", "Haryana", Role.PET_OWNER);
        User rahul = user("Rahul Verma", "rahul@pawcare.demo", "Bengaluru", "Karnataka", Role.PET_OWNER);
        User seller = user("Happy Tails Kennel", "seller@pawcare.demo", "Pune", "Maharashtra", Role.SELLER, Role.PET_OWNER);
        User hospitalMgr = user("Anil Kapoor (Hospital Admin)", "hospital@pawcare.demo", "New Delhi", "Delhi", Role.ORG_MANAGER, Role.PET_OWNER);
        User labMgr = user("Sunita Rao (Lab Manager)", "lab@pawcare.demo", "Gurugram", "Haryana", Role.ORG_MANAGER, Role.PET_OWNER);
        User pharmMgr = user("Farhan Ali (Pharmacist)", "pharmacy@pawcare.demo", "Gurugram", "Haryana", Role.ORG_MANAGER, Role.PET_OWNER);
        User hubMgr = user("Kavya Nair (Rescue Lead)", "shelter@pawcare.demo", "Bengaluru", "Karnataka", Role.ORG_MANAGER, Role.PET_OWNER);
        User groomMgr = user("Rohit Malhotra (Groomer)", "grooming@pawcare.demo", "Gurugram", "Haryana", Role.ORG_MANAGER, Role.PET_OWNER);
        User drAnita = user("Dr. Anita Desai", "doctor@pawcare.demo", "New Delhi", "Delhi", Role.DOCTOR, Role.PET_OWNER);
        User drVikram = user("Dr. Vikram Singh", "vikram@pawcare.demo", "Gurugram", "Haryana", Role.DOCTOR, Role.PET_OWNER);
        User drSana = user("Dr. Sana Khan", "sana@pawcare.demo", "Bengaluru", "Karnataka", Role.DOCTOR, Role.PET_OWNER);
        User drArjun = user("Dr. Arjun Menon", "arjun@pawcare.demo", "Bengaluru", "Karnataka", Role.DOCTOR, Role.PET_OWNER);
        User drNew = user("Dr. Rohan Gupta", "newdoctor@pawcare.demo", "Pune", "Maharashtra", Role.DOCTOR, Role.PET_OWNER);

        // ---- organizations ----
        Organization delhiHospital = org(hospitalMgr, OrgType.HOSPITAL, "CarePaws Veterinary Hospital", "New Delhi", "Delhi",
                "24x7 multi-speciality veterinary hospital with ICU, surgery and diagnostics.", "B-14, Defence Colony, New Delhi",
                "+91 98100 11111", "Open 24 hours", List.of("ICU", "Surgery", "X-Ray", "Ultrasound", "Pharmacy", "Boarding"),
                List.of("DOG", "CAT", "BIRD", "RABBIT"), true, true, true, VerificationStatus.VERIFIED, 4.7);
        Organization blrClinic = org(hospitalMgr, OrgType.HOSPITAL, "Whiskers & Wags Clinic", "Bengaluru", "Karnataka",
                "Friendly neighbourhood clinic for routine care, vaccination and dental.", "80 Feet Rd, Indiranagar, Bengaluru",
                "+91 98450 22222", "Mon-Sat 9:00-21:00", List.of("Vaccination", "Dental", "Grooming"),
                List.of("DOG", "CAT"), false, true, true, VerificationStatus.VERIFIED, 4.5);
        org(hospitalMgr, OrgType.HOSPITAL, "Sunrise Pet Care Centre", "Pune", "Maharashtra", "New clinic awaiting verification.",
                "Baner Rd, Pune", "+91 98220 33333", "Mon-Sun 10:00-20:00", List.of("Vaccination"), List.of("DOG", "CAT"),
                false, false, false, VerificationStatus.PENDING, 0);
        Organization lab = org(labMgr, OrgType.LABORATORY, "PetPath Diagnostics", "Gurugram", "Haryana",
                "NABL-style quality processes for veterinary pathology and imaging. Home sample collection available.",
                "Sector 29, Gurugram", "+91 98110 44444", "Mon-Sat 7:00-19:00", List.of("Pathology", "X-Ray", "Ultrasound"),
                List.of("DOG", "CAT", "BIRD", "RABBIT"), false, true, false, VerificationStatus.VERIFIED, 4.6);
        Organization pharmacy = org(pharmMgr, OrgType.PHARMACY, "VetMeds Pharmacy", "Gurugram", "Haryana",
                "Licensed veterinary pharmacy. Prescription medicines dispensed only against a valid prescription.",
                "DLF Phase 4, Gurugram", "+91 98111 55555", "Daily 9:00-22:00", List.of("Home delivery", "Cold chain"),
                List.of("DOG", "CAT", "BIRD", "RABBIT"), false, true, false, VerificationStatus.VERIFIED, 4.4);
        Organization hub = org(hubMgr, OrgType.WELFARE_HUB, "Second Chance Animal Rescue", "Bengaluru", "Karnataka",
                "Volunteer-run rescue rehabilitating injured and abandoned street animals since 2015.",
                "Whitefield, Bengaluru", "+91 98451 66666", "Visits by appointment", List.of("Adoption", "Foster care", "Rescue"),
                List.of("DOG", "CAT"), false, false, false, VerificationStatus.VERIFIED, 4.9);
        Organization groomer = org(groomMgr, OrgType.SERVICE_PROVIDER, "Fluffy Fresh Grooming & Boarding", "Gurugram", "Haryana",
                "Professional grooming, spa and cage-free boarding.", "Golf Course Rd, Gurugram", "+91 98112 77777",
                "Daily 8:00-20:00", List.of("Grooming", "Boarding", "Training"), List.of("DOG", "CAT"), false, true, false,
                VerificationStatus.VERIFIED, 4.8);

        service(groomer, "Full Grooming (bath, haircut, nails)", "GROOMING", 1499, 90);
        service(groomer, "Medicated Bath", "BATHING", 799, 45);
        service(groomer, "Cage-free Boarding (per night)", "BOARDING", 999, null);
        service(groomer, "Basic Obedience Training (4 sessions)", "TRAINING", 4999, 60);
        service(groomer, "Dog Walking (30 min)", "WALKING", 249, 30);
        service(delhiHospital, "Emergency & Critical Care", "MEDICAL", null, null);

        // ---- doctors ----
        Doctor anita = doctor(drAnita, "BVSc & AH, MVSc (Surgery)", "VCI-DL-10234", "Small Animal Surgery", 14, delhiHospital,
                "New Delhi", "Delhi", List.of("English", "Hindi"), List.of("IN_CLINIC", "ONLINE"), 800, 0, 500, 30,
                VerificationStatus.VERIFIED, 4.8, "Senior surgeon focused on orthopaedics and soft-tissue surgery.");
        Doctor vikram = doctor(drVikram, "BVSc & AH", "VCI-HR-22871", "General Practice & Vaccination", 8, null,
                "Gurugram", "Haryana", List.of("English", "Hindi", "Punjabi"), List.of("IN_CLINIC", "HOME_VISIT", "ONLINE"),
                600, 1200, 400, 30, VerificationStatus.VERIFIED, 4.6, "Home-visit friendly vet for routine care and vaccinations.");
        Doctor sana = doctor(drSana, "BVSc, MVSc (Dermatology)", "VCI-KA-31560", "Dermatology", 10, blrClinic,
                "Bengaluru", "Karnataka", List.of("English", "Hindi", "Urdu", "Kannada"), List.of("IN_CLINIC", "ONLINE"),
                900, 0, 600, 20, VerificationStatus.VERIFIED, 4.9, "Skin, coat and allergy specialist for dogs and cats.");
        Doctor arjun = doctor(drArjun, "BVSc & AH, PG Dip (Avian & Exotics)", "VCI-KA-40112", "Birds & Exotic Pets", 6, blrClinic,
                "Bengaluru", "Karnataka", List.of("English", "Malayalam", "Kannada"), List.of("IN_CLINIC", "HOME_VISIT"),
                700, 1500, 0, 30, VerificationStatus.VERIFIED, 4.5, "Care for birds, rabbits and small mammals.");
        doctor(drNew, "BVSc & AH", "VCI-MH-55120", "General Practice", 2, null, "Pune", "Maharashtra", List.of("English", "Marathi"),
                List.of("IN_CLINIC"), 500, 0, 0, 30, VerificationStatus.PENDING, 0, "Recently registered - awaiting verification.");

        for (Doctor d : List.of(anita, vikram, sana, arjun)) {
            for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)) {
                avail(d, day, "10:00", "13:00", d.getConsultationTypes().getFirst());
                if (d.getConsultationTypes().contains("ONLINE")) avail(d, day, "18:00", "20:00", "ONLINE");
                if (d.getConsultationTypes().contains("HOME_VISIT")) avail(d, day, "15:00", "17:00", "HOME_VISIT");
            }
            avail(d, DayOfWeek.SUNDAY, "10:00", "12:00", d.getConsultationTypes().getFirst());
        }

        // ---- pets ----
        Pet bruno = pet(priya, "Bruno", "DOG", "Labrador Retriever", "MALE", LocalDate.now().minusYears(3).minusMonths(2), 28.5,
                "Golden", "CHIP-356-001", "Chicken protein", null, null);
        Pet misty = pet(priya, "Misty", "CAT", "Indian Domestic Shorthair", "FEMALE", LocalDate.now().minusYears(1).minusMonths(4), 3.8,
                "Grey tabby", null, null, null, null);
        Pet kiwi = pet(rahul, "Kiwi", "BIRD", "Budgerigar", "MALE", LocalDate.now().minusMonths(14), 0.04, "Green-yellow",
                null, null, null, null);
        pet(rahul, "Simba", "DOG", "Indie", "MALE", LocalDate.now().minusYears(5), 18.0, "Fawn", null, null, "Mild hip dysplasia", null);

        // ---- appointment history and upcoming bookings ----
        Instant past = LocalDate.now(ist).minusDays(20).atTime(10, 30).atZone(ist).toInstant();
        Appointment done = appt(bruno, priya, anita, "IN_CLINIC", past, "COMPLETED", "Limping on left hind leg", 800);
        done.setDoctorNotes("Mild soft-tissue strain. Rest for 10 days, restricted walks.");
        done.setReviewed(false);
        record(bruno, "CONSULTATION", "Soft-tissue strain - left hind leg", "Mild strain, no fracture on palpation. Rest 10 days.",
                past.atZone(ist).toLocalDate(), anita, done.getId());
        record(bruno, "VACCINATION", "Rabies vaccination", "Annual rabies vaccine administered.", LocalDate.now().minusMonths(11), vikram, null);
        record(bruno, "VACCINATION", "DHPPi + Lepto", "Annual combination vaccine.", LocalDate.now().minusMonths(11), vikram, null);
        record(bruno, "WEIGHT", "Weight check", "28.5 kg - healthy range for breed.", LocalDate.now().minusDays(20), anita, null);
        record(misty, "VACCINATION", "Tricat vaccine", "Core feline vaccine.", LocalDate.now().minusMonths(10), vikram, null);
        Prescription rx = new Prescription();
        rx.setPetId(bruno.getId());
        rx.setDoctorId(anita.getId());
        rx.setDoctorName(anita.getFullName());
        rx.setAppointmentId(done.getId());
        rx.setNotes("Soft-tissue strain");
        rx.setIssuedDate(past.atZone(ist).toLocalDate());
        rx.setValidUntil(LocalDate.now(ist).plusDays(40));
        rx.getItems().add(rxItem("Meloxicam Oral Suspension", "1.5 ml", "Once daily after food", "5 days"));
        rx.getItems().add(rxItem("Joint Support Chews", "1 chew", "Once daily", "30 days"));
        prescriptions.save(rx);
        reminder(bruno, "Annual rabies booster", "BOOSTER", LocalDate.now(ist).plusDays(25), anita);
        reminder(bruno, "Deworming", "DEWORMING", LocalDate.now(ist).plusDays(2), vikram);
        reminder(misty, "Annual Tricat booster", "VACCINATION", LocalDate.now(ist).plusDays(45), vikram);
        reminder(kiwi, "Routine health check-up", "CHECKUP", LocalDate.now(ist).plusDays(10), arjun);

        LocalDate next = LocalDate.now(ist).plusDays(2);
        while (next.getDayOfWeek() == DayOfWeek.SUNDAY) next = next.plusDays(1);
        appt(misty, priya, vikram, "HOME_VISIT", next.atTime(15, 0).atZone(ist).toInstant(), "CONFIRMED", "Annual check-up", 1200);
        appt(kiwi, rahul, arjun, "IN_CLINIC", next.atTime(11, 0).atZone(ist).toInstant(), "PENDING", "Feather plucking", 700);

        // ---- lab tests ----
        test(lab, "Complete Blood Count (CBC)", "BLOOD", "Blood", 650, true, 12);
        test(lab, "Liver & Kidney Function Panel", "BLOOD", "Blood", 1400, true, 24);
        test(lab, "Tick Fever Panel (PCR)", "BLOOD", "Blood", 2200, true, 48);
        test(lab, "Urinalysis", "URINE", "Urine", 450, true, 12);
        test(lab, "Fecal Parasite Examination", "STOOL", "Stool", 400, true, 12);
        test(lab, "Digital X-Ray (per view)", "XRAY", null, 900, false, 4);
        test(lab, "Abdominal Ultrasound", "ULTRASOUND", null, 1800, false, 4);

        // ---- medicines ----
        med(pharmacy, "Meloxicam Oral Suspension", "Boehringer (demo)", "PAIN_RELIEF", 420, 40, true, "MX2401", 18);
        med(pharmacy, "Amoxicillin-Clavulanate Tablets", "Generic (demo)", "ANTIBIOTIC", 310, 60, true, "AC2407", 14);
        med(pharmacy, "Joint Support Chews", "PetVital (demo)", "SUPPLEMENT", 899, 25, false, "JS2410", 20);
        med(pharmacy, "Broad-Spectrum Dewormer Tablet", "Generic (demo)", "ANTIPARASITIC", 180, 120, false, "DW2402", 24);
        med(pharmacy, "Tick & Flea Spot-on (10-20 kg)", "Generic (demo)", "ANTIPARASITIC", 650, 35, false, "TF2405", 16);
        med(pharmacy, "Omega-3 Skin & Coat Oil", "PetVital (demo)", "SUPPLEMENT", 549, 30, false, "OM2409", 12);
        med(pharmacy, "Ear Cleaning Solution", "Generic (demo)", "EYE_EAR", 299, 50, false, "EC2403", 22);
        med(pharmacy, "Probiotic Paste", "Generic (demo)", "DIGESTIVE", 399, 0, false, "PB2404", 10);

        // ---- marketplace ----
        listing(seller, "Golden Retriever puppies - KCI registered parents", "DOG", "Golden Retriever", 3, "Pune", 35000,
                "Dewormed twice, first vaccination done, vet health certificate available.", "APPROVED");
        listing(seller, "Pair of captive-bred cockatiels", "BIRD", "Cockatiel", 8, "Pune", 6000,
                "Hand-tamed, captive-bred, health checked.", "APPROVED");
        listing(seller, "Holland Lop rabbit", "RABBIT", "Holland Lop", 5, "Pune", 4500, "Litter trained, vaccinated.", "PENDING_APPROVAL");

        // ---- adoption ----
        adopt(hub, "ADOPTION", "Luna", "DOG", "Indie", 18, "FEMALE", "Healthy, sterilised", "Rabies + DHPPi done",
                "Rescued from a construction site as a puppy; very gentle with kids.", "Bengaluru");
        adopt(hub, "ADOPTION", "Tiger", "CAT", "Indian Domestic", 10, "MALE", "Healthy, neutered", "Tricat done",
                "Found alone in a parking lot. Playful and loves laps.", "Bengaluru");
        adopt(hub, "ADOPTION", "Rocky", "DOG", "Indie mix", 36, "MALE", "Three-legged, fully adapted", "All vaccines up to date",
                "Survived a road accident; now confident and active. Needs a ground-floor home.", "Bengaluru");
        adopt(hub, "FOSTER", "Pepper & Salt", "CAT", "Indian Domestic", 2, "FEMALE", "Bottle-fed kittens", "Too young",
                "Need a foster home for 6 weeks until they can be vaccinated.", "Bengaluru");

        // ---- lost & found ----
        lost(rahul, "LOST", "DOG", "Coco", "Small brown Indie with a red collar, answers to Coco.", "Near HSR Layout Sector 2 park",
                "Bengaluru", "+91 90000 12345");
        lost(priya, "FOUND", "CAT", null, "White cat with blue eyes, very friendly, found near the metro station.",
                "MG Road metro, Gurugram", "Gurugram", "+91 90000 67890");

        // ---- disease info ----
        DiseaseReport report = new DiseaseReport();
        report.setReporterId(rahul.getId());
        report.setReporterName(rahul.getFullName());
        report.setAnimalType("DOG");
        report.setSuspectedDisease("Canine distemper (suspected)");
        report.setSymptoms("Nasal discharge, coughing and twitching in 3 street dogs.");
        report.setLocation("Koramangala 5th Block");
        report.setCity("Bengaluru");
        report.setState("Karnataka");
        report.setAffectedCount(3);
        report.setDateObserved(LocalDate.now(ist).minusDays(1));
        report.setStatus("SUBMITTED");
        diseaseReports.save(report);

        alert("[Demo data] Suspected parvovirus cases in puppies", "Canine Parvovirus", List.of("DOG"), "Gurugram", "Haryana",
                "Gurugram (Sectors 40-57)", "SUSPECTED", "MEDIUM",
                "Vomiting, bloody diarrhoea, lethargy, loss of appetite in unvaccinated puppies.",
                "Spreads through contact with infected faeces and contaminated surfaces; the virus survives long in the environment.",
                "Keep puppies away from public areas until their vaccination course is complete; disinfect surfaces.",
                "Core puppy vaccination course as advised by your veterinarian.",
                "Contact a vet immediately if your puppy shows symptoms. This is an unconfirmed concern under review.",
                List.of("Demo source - replace with an official veterinary bulletin"));
        alert("[Demo data] Avian influenza advisory for backyard poultry", "Avian Influenza", List.of("BIRD"), null, "Karnataka",
                "Karnataka (demo region)", "CONFIRMED", "HIGH",
                "Sudden deaths, swelling of head, reduced egg production in poultry; respiratory distress.",
                "Spread through contact with infected birds, droppings and contaminated equipment.",
                "Avoid contact with sick or dead birds, keep pet birds indoors, report unusual bird deaths to authorities.",
                null,
                "Follow instructions issued by the State Animal Husbandry Department. This record is sample data for the demo.",
                List.of("Demo source - replace with State Animal Husbandry Department notice",
                        "World Organisation for Animal Health (WOAH) - https://www.woah.org"));

        // ---- community ----
        Community dogLovers = community("Dog Lovers Club", "Everything dogs: training tips, meetups and stories.", "DOGS");
        Community cats = community("Cat Owners Community", "Share your cat's quirks and get advice.", "CATS");
        community("Golden Retriever Community", "For Goldie parents across India.", "BREED");
        Community rescue = community("Animal Rescue Community", "Coordinate rescues and help street animals.", "RESCUE");
        community("Veterinary Awareness Community", "Verified vets share preventive-care advice.", "EDUCATION");
        join(dogLovers, priya, rahul, drVikram, seller);
        join(cats, priya, drSana);
        join(rescue, rahul, hubMgr);
        post(dogLovers, priya, "Bruno finally learned 'stay' after two weeks of practice! Short sessions and treats work wonders.", false);
        post(dogLovers, drVikram, "Monsoon tip: check your dog's paws and between toes after walks. Moisture can cause fungal infections - dry them well.", true);
        post(cats, drSana, "Hairballs more than twice a week are not normal. Talk to your vet about diet and grooming.", true);
        post(rescue, hubMgr, "We need two foster homes in Whitefield for bottle-fed kittens. Supplies provided!", false);

        // ---- knowledge centre ----
        article("Puppy vaccination basics", "VACCINATION", "Why the core vaccine course matters and how to plan it with your vet.",
                "Puppies receive some immunity from their mother, but it fades in the first weeks of life. A core vaccination course, "
                        + "scheduled by your veterinarian, protects against serious diseases such as parvovirus and distemper. "
                        + "Keep a record of every dose in PawCare and enable reminders so boosters are not missed. "
                        + "Always follow the schedule your own veterinarian prescribes.", "Dr. Vikram Singh");
        article("Feeding your adult dog", "NUTRITION", "Portion control, treats and fresh water.",
                "Measure meals instead of free-feeding, keep treats under about a tenth of daily calories, and make fresh water "
                        + "available at all times. Ask your vet to assess body condition at each visit.", "Dr. Anita Desai");
        article("Spotting skin allergies early", "HEALTH_CONDITIONS", "Itching, redness and recurrent ear problems.",
                "Persistent scratching, licking of paws, redness and recurring ear infections can point to allergies. "
                        + "Note when symptoms occur and share the pattern with your veterinarian.", "Dr. Sana Khan");
        article("Responsible adoption checklist", "RESPONSIBLE_OWNERSHIP", "Questions to ask yourself before adopting.",
                "Consider time, space, budget for veterinary care, and long-term commitment. Adopting from a verified welfare "
                        + "organisation helps you find a pet whose needs match your home.", "PawCare Editorial Team");
        article("Heat safety for pets", "PREVENTIVE_CARE", "Keep pets safe during Indian summers.",
                "Walk early morning or late evening, avoid hot pavements, provide shade and water, and never leave pets in a "
                        + "parked car. Heavy panting, drooling and weakness need urgent veterinary attention.", "Dr. Arjun Menon");

        notifications.notify(priya.getId(), "VACCINATION_REMINDER", "Deworming due soon", "Bruno is due for deworming in 2 days.",
                "/pets/" + bruno.getId());
        notifications.notify(priya.getId(), "APPOINTMENT", "Appointment confirmed",
                "Misty's home visit with Dr. Vikram Singh is confirmed.", "/appointments");
        notifications.notify(admin.getId(), "VERIFICATION", "Items awaiting verification",
                "1 doctor and 1 hospital are waiting for review.", "/admin");
        notifications.notify(alertsMgr.getId(), "DISEASE_REPORT", "New disease report to review",
                "Suspected canine distemper in Bengaluru.", "/disease-alerts/manage");
        log.info("Demo data ready. Log in with e.g. owner@pawcare.demo / doctor@pawcare.demo / admin@pawcare.demo");
    }

    // ---------- helpers ----------
    private User user(String name, String email, String city, String state, Role... roles) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPhone("+91 90000 0" + (10000 + Math.abs(email.hashCode() % 89999)));
        u.setPasswordHash(hash);
        u.setCity(city);
        u.setState(state);
        u.setCountry("India");
        u.setEmailVerified(true);
        u.getRoles().addAll(List.of(roles));
        return users.save(u);
    }

    private Organization org(User owner, OrgType type, String name, String city, String state, String desc, String address,
                             String phone, String hours, List<String> facilities, List<String> animals, boolean emergency,
                             boolean home, boolean online, VerificationStatus status, double rating) {
        Organization o = new Organization();
        o.setType(type);
        o.setName(name);
        o.setCity(city);
        o.setState(state);
        o.setDescription(desc);
        o.setAddress(address);
        o.setPhone(phone);
        o.setEmail(name.toLowerCase().replaceAll("[^a-z]", "") + "@example.com");
        o.setOpeningHours(hours);
        o.setFacilities(new ArrayList<>(facilities));
        o.setAnimalTypes(new ArrayList<>(animals));
        o.setEmergencyServices(emergency);
        o.setHomeService(home);
        o.setOnlineConsultation(online);
        o.setVerificationStatus(status);
        o.setRegistrationNumber("REG-" + Math.abs(name.hashCode() % 100000));
        o.setRating(BigDecimal.valueOf(rating));
        o.setRatingCount(rating > 0 ? 20 + Math.abs(name.hashCode() % 200) : 0);
        o.setOwnerId(owner.getId());
        orgs.save(o);
        OrganizationMember m = new OrganizationMember();
        m.setOrganizationId(o.getId());
        m.setUserId(owner.getId());
        m.setMemberRole("OWNER");
        orgMembers.save(m);
        return o;
    }

    private void service(Organization o, String name, String category, Integer price, Integer minutes) {
        OrgService s = new OrgService();
        s.setOrganizationId(o.getId());
        s.setName(name);
        s.setCategory(category);
        s.setPrice(price == null ? null : BigDecimal.valueOf(price));
        s.setDurationMinutes(minutes);
        orgServices.save(s);
    }

    private Doctor doctor(User u, String qual, String reg, String spec, int exp, Organization hospital, String city, String state,
                          List<String> langs, List<String> types, int clinic, int home, int online, int slot,
                          VerificationStatus status, double rating, String bio) {
        Doctor d = new Doctor();
        d.setUserId(u.getId());
        d.setFullName(u.getFullName().replace("Dr. ", ""));
        d.setEmail(u.getEmail());
        d.setPhone(u.getPhone());
        d.setQualification(qual);
        d.setRegistrationNumber(reg);
        d.setSpecialization(spec);
        d.setExperienceYears(exp);
        d.setHospitalId(hospital == null ? null : hospital.getId());
        d.setCity(city);
        d.setState(state);
        d.setLanguages(new ArrayList<>(langs));
        d.setConsultationTypes(new ArrayList<>(types));
        d.setServiceAreas(new ArrayList<>(types.contains("HOME_VISIT") ? List.of(city) : List.of()));
        d.setClinicFee(BigDecimal.valueOf(clinic));
        d.setHomeVisitFee(BigDecimal.valueOf(home));
        d.setOnlineFee(BigDecimal.valueOf(online));
        d.setSlotMinutes(slot);
        d.setVerificationStatus(status);
        d.setRating(BigDecimal.valueOf(rating));
        d.setRatingCount(rating > 0 ? 30 + Math.abs(reg.hashCode() % 150) : 0);
        d.setBio(bio);
        return doctors.save(d);
    }

    private void avail(Doctor d, DayOfWeek day, String from, String to, String type) {
        DoctorAvailability a = new DoctorAvailability();
        a.setDoctorId(d.getId());
        a.setDayOfWeek(day.name());
        a.setStartTime(LocalTime.parse(from));
        a.setEndTime(LocalTime.parse(to));
        a.setConsultationType(type);
        availability.save(a);
    }

    private Pet pet(User owner, String name, String type, String breed, String gender, LocalDate dob, double weight,
                    String colour, String chip, String allergies, String conditions, String meds) {
        Pet p = new Pet();
        p.setOwnerId(owner.getId());
        p.setName(name);
        p.setAnimalType(type);
        p.setBreed(breed);
        p.setGender(gender);
        p.setDateOfBirth(dob);
        p.setWeightKg(BigDecimal.valueOf(weight));
        p.setColour(colour);
        p.setMicrochipNumber(chip);
        p.setAllergies(allergies);
        p.setExistingConditions(conditions);
        p.setCurrentMedications(meds);
        return pets.save(p);
    }

    private Appointment appt(Pet pet, User owner, Doctor d, String type, Instant start, String status, String reason, int fee) {
        Appointment a = new Appointment();
        a.setPetId(pet.getId());
        a.setOwnerId(owner.getId());
        a.setDoctorId(d.getId());
        a.setHospitalId(d.getHospitalId());
        a.setPetName(pet.getName());
        a.setOwnerName(owner.getFullName());
        a.setDoctorName(d.getFullName());
        a.setConsultationType(type);
        a.setStartTime(start);
        a.setEndTime(start.plus(Duration.ofMinutes(d.getSlotMinutes())));
        a.setStatus(status);
        a.setReason(reason);
        a.setFee(BigDecimal.valueOf(fee));
        a.setPaymentStatus("COMPLETED".equals(status) ? "PAID" : "PAY_AT_CLINIC");
        return appointments.save(a);
    }

    private void record(Pet pet, String type, String title, String desc, LocalDate date, Doctor d, UUID apptId) {
        MedicalRecord r = new MedicalRecord();
        r.setPetId(pet.getId());
        r.setRecordType(type);
        r.setTitle(title);
        r.setDescription(desc);
        r.setRecordDate(date);
        r.setDoctorId(d.getId());
        r.setDoctorName(d.getFullName());
        r.setAppointmentId(apptId);
        r.setCreatedBy(d.getUserId());
        records.save(r);
    }

    private static PrescriptionItem rxItem(String name, String dosage, String freq, String duration) {
        PrescriptionItem i = new PrescriptionItem();
        i.setMedicineName(name);
        i.setDosage(dosage);
        i.setFrequency(freq);
        i.setDuration(duration);
        return i;
    }

    private void reminder(Pet pet, String title, String type, LocalDate due, Doctor d) {
        VaccinationReminder r = new VaccinationReminder();
        r.setPetId(pet.getId());
        r.setTitle(title);
        r.setReminderType(type);
        r.setDueDate(due);
        r.setNotes("As prescribed by Dr. " + d.getFullName());
        r.setCreatedBy(d.getUserId());
        reminders.save(r);
    }

    private void test(Organization lab, String name, String cat, String sample, int price, boolean home, int hours) {
        DiagnosticTest t = new DiagnosticTest();
        t.setLaboratoryId(lab.getId());
        t.setName(name);
        t.setCategory(cat);
        t.setSampleType(sample);
        t.setPrice(BigDecimal.valueOf(price));
        t.setHomeCollection(home && sample != null);
        t.setTurnaroundHours(hours);
        tests.save(t);
    }

    private void med(Organization ph, String name, String mfr, String cat, int price, int stock, boolean rx, String batch,
                     int monthsToExpiry) {
        Medicine m = new Medicine();
        m.setPharmacyId(ph.getId());
        m.setName(name);
        m.setManufacturer(mfr);
        m.setCategory(cat);
        m.setDescription(rx ? "Prescription required. Use only as directed by a veterinarian." : "Over-the-counter pet care product.");
        m.setPrice(BigDecimal.valueOf(price));
        m.setStock(stock);
        m.setPrescriptionRequired(rx);
        m.setBatchNumber(batch);
        m.setExpiryDate(LocalDate.now().plusMonths(monthsToExpiry));
        medicines.save(m);
    }

    private void listing(User seller, String title, String type, String breed, int age, String city, int price, String health,
                         String status) {
        Listing l = new Listing();
        l.setSellerId(seller.getId());
        l.setSellerName(seller.getFullName());
        l.setTitle(title);
        l.setDescription(title + ". Visit by appointment; buyer screening applies.");
        l.setAnimalType(type);
        l.setBreed(breed);
        l.setAgeMonths(age);
        l.setCity(city);
        l.setState("Maharashtra");
        l.setHealthInfo(health);
        l.setVaccinated(true);
        l.setPrice(BigDecimal.valueOf(price));
        l.setContactPhone(seller.getPhone());
        l.setStatus(status);
        if ("APPROVED".equals(status)) l.setExpiresAt(LocalDate.now().plusDays(60));
        listings.save(l);
    }

    private void adopt(Organization hub, String kind, String name, String type, String breed, int age, String gender,
                       String health, String vacc, String story, String city) {
        AdoptionListing l = new AdoptionListing();
        l.setOrganizationId(hub.getId());
        l.setOrganizationName(hub.getName());
        l.setKind(kind);
        l.setName(name);
        l.setAnimalType(type);
        l.setBreed(breed);
        l.setAgeMonths(age);
        l.setGender(gender);
        l.setHealthStatus(health);
        l.setVaccinationDetails(vacc);
        l.setRescueBackground(story);
        l.setCity(city);
        l.setRequirements("Home visit before adoption, commitment to sterilisation and annual vaccination.");
        l.setStatus("AVAILABLE");
        adoptionListings.save(l);
    }

    private void lost(User u, String type, String animal, String petName, String desc, String where, String city, String phone) {
        LostFoundPost p = new LostFoundPost();
        p.setUserId(u.getId());
        p.setUserName(u.getFullName());
        p.setPostType(type);
        p.setAnimalType(animal);
        p.setPetName(petName);
        p.setDescription(desc);
        p.setLastSeenLocation(where);
        p.setCity(city);
        p.setSeenAt(LocalDate.now(ist).minusDays(1));
        p.setContactPhone(phone);
        p.setStatus("OPEN");
        lostFound.save(p);
    }

    private void alert(String title, String disease, List<String> species, String city, String state, String region, String status,
                       String severity, String symptoms, String transmission, String prevention, String vaccination,
                       String actions, List<String> sources) {
        DiseaseAlert a = new DiseaseAlert();
        a.setTitle(title);
        a.setDiseaseName(disease);
        a.setSpecies(new ArrayList<>(species));
        a.setCity(city);
        a.setState(state);
        a.setRegionLabel(region);
        a.setStatus(status);
        a.setSeverity(severity);
        a.setSymptoms(symptoms);
        a.setTransmission(transmission);
        a.setPreventiveMeasures(prevention);
        a.setVaccinationInfo(vaccination);
        a.setRecommendedActions(actions);
        a.setSources(new ArrayList<>(sources));
        a.setPublished(true);
        a.setPublishedAt(Instant.now());
        diseaseAlerts.save(a);
    }

    private Community community(String name, String desc, String cat) {
        Community c = new Community();
        c.setName(name);
        c.setDescription(desc);
        c.setCategory(cat);
        return communities.save(c);
    }

    private void join(Community c, User... members) {
        for (User u : members) {
            CommunityMember m = new CommunityMember();
            m.setCommunityId(c.getId());
            m.setUserId(u.getId());
            communityMembers.save(m);
        }
        c.setMemberCount(c.getMemberCount() + members.length);
    }

    private void post(Community c, User author, String content, boolean educational) {
        CommunityPost p = new CommunityPost();
        p.setCommunityId(c.getId());
        p.setAuthorId(author.getId());
        p.setAuthorName(author.getFullName());
        p.setContent(content);
        p.setEducational(educational);
        p.setLikeCount(educational ? 12 : 5);
        posts.save(p);
    }

    private void article(String title, String cat, String summary, String body, String author) {
        Article a = new Article();
        a.setTitle(title);
        a.setCategory(cat);
        a.setSummary(summary);
        a.setBody(body);
        a.setAuthorName(author);
        articles.save(a);
    }
}
