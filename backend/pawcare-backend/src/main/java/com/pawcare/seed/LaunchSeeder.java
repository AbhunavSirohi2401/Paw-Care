package com.pawcare.seed;

import com.pawcare.common.Enums.Role;
import com.pawcare.community.Community;
import com.pawcare.community.CommunityRepository;
import com.pawcare.config.AppProperties;
import com.pawcare.identity.User;
import com.pawcare.identity.UserRepository;
import com.pawcare.knowledge.Article;
import com.pawcare.knowledge.ArticleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Runs after the demo seeder.
 * 1. In every mode: creates the first administrator from ADMIN_EMAIL / ADMIN_PASSWORD if that account does not exist.
 *    An existing account is never promoted, so nobody can pre-register the admin email to gain admin rights.
 * 2. In launch mode: adds starter communities and general-guidance articles once, with no fictional people.
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class LaunchSeeder implements ApplicationRunner {
    private final AppProperties props;
    private final UserRepository users;
    private final CommunityRepository communities;
    private final ArticleRepository articles;
    private final PasswordEncoder encoder;

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;
    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;
    @Value("${ADMIN_NAME:PawCare Admin}")
    private String adminName;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        bootstrapAdmin();
        if (props.launchMode() && communities.count() == 0 && articles.count() == 0) seedStarterContent();
        if (props.launchMode() && users.findIdsByRole(Role.ADMIN).isEmpty()) {
            log.warn("No administrator exists. Set ADMIN_EMAIL and ADMIN_PASSWORD (12+ characters) and restart.");
        }
    }

    private void bootstrapAdmin() {
        if (adminEmail.isBlank() || adminPassword.isBlank()) return;
        String email = adminEmail.trim().toLowerCase();
        if (users.findByEmailIgnoreCase(email).isPresent()) return;
        if (adminPassword.length() < 12) {
            log.error("ADMIN_PASSWORD must be at least 12 characters; administrator {} was not created", email);
            return;
        }
        User u = new User();
        u.setFullName(adminName);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(adminPassword));
        u.setCountry("India");
        u.setEmailVerified(true);
        u.getRoles().addAll(List.of(Role.ADMIN, Role.DISEASE_MANAGER, Role.PET_OWNER));
        users.save(u);
        log.info("Administrator account created for {}", email);
    }

    private void seedStarterContent() {
        community("Dog Parents India", "Training, health questions, meetups and stories from dog parents across India.", "DOGS");
        community("Cat Parents India", "Advice and stories for cat parents.", "CATS");
        community("Street Animal Rescue & Feeding", "Coordinate rescues, feeding drives and foster homes for community animals.", "RESCUE");
        community("Birds, Rabbits & Small Pets", "Care tips for birds, rabbits, hamsters, guinea pigs and fish.", "OTHER");
        community("Ask a Vet", "Verified veterinarians share preventive-care advice. Not a substitute for a consultation.", "EDUCATION");

        article("Puppy and kitten vaccination basics", "VACCINATION",
                "Why the core vaccine course matters and how to plan it with your vet.",
                "Young animals get some protection from their mother, but it fades in the first weeks of life. A core vaccination "
                        + "course planned by your veterinarian protects against serious diseases such as parvovirus, distemper and "
                        + "rabies in dogs, and panleukopenia and rabies in cats. Record every dose in PawCare and turn on reminders so "
                        + "boosters are not missed. Always follow the schedule your own veterinarian prescribes.");
        article("If an animal bites or scratches you", "FIRST_AID",
                "Immediate steps after a bite or scratch, and why you must see a doctor the same day.",
                "Wash the wound straight away with soap and running water for at least 15 minutes, then apply an antiseptic. "
                        + "Do not cover deep wounds tightly. See a doctor or go to a government hospital the same day: they will decide "
                        + "whether you need rabies post-exposure vaccination. Rabies is almost always fatal once symptoms appear, "
                        + "so never wait. If the animal is a pet, note its vaccination history and tell the doctor.");
        article("Feeding your adult dog", "NUTRITION", "Portion control, treats and fresh water.",
                "Measure meals instead of free-feeding, keep treats to a small share of daily calories, and make fresh water "
                        + "available at all times. Avoid chocolate, grapes and raisins, onions, garlic and anything sweetened with "
                        + "xylitol. Ask your vet to check body condition at each visit.");
        article("Heat safety for pets", "PREVENTIVE_CARE", "Keeping pets safe in Indian summers.",
                "Walk early in the morning or late in the evening, test pavements with your hand, provide shade and water, and "
                        + "never leave a pet in a parked car. Heavy panting, drooling, vomiting or weakness can mean heatstroke and "
                        + "need urgent veterinary attention.");
        article("Monsoon care for pets", "PREVENTIVE_CARE", "Paws, ticks and stomach upsets in the rainy season.",
                "Dry paws and the skin between the toes after walks to prevent fungal infections. Check for ticks daily and ask "
                        + "your vet about tick and flea prevention. Keep pets away from stagnant water and puddles, which can spread "
                        + "infections such as leptospirosis.");
        article("Spotting skin allergies early", "HEALTH_CONDITIONS", "Itching, redness and repeated ear problems.",
                "Constant scratching, paw licking, red skin and repeated ear infections can point to allergies or parasites. "
                        + "Note when symptoms happen and share the pattern with your veterinarian rather than trying home remedies.");
        article("Responsible adoption checklist", "RESPONSIBLE_OWNERSHIP", "Questions to ask yourself before adopting.",
                "Think about time, space, budget for food and veterinary care, and a commitment of 10 to 15 years or more. "
                        + "Adopting from a verified welfare organisation helps you find a pet whose needs match your home. "
                        + "Plan for vaccination, deworming and sterilisation in the first months.");
        log.info("Launch mode: starter communities and articles created");
    }

    private void community(String name, String desc, String category) {
        Community c = new Community();
        c.setName(name);
        c.setDescription(desc);
        c.setCategory(category);
        communities.save(c);
    }

    private void article(String title, String category, String summary, String body) {
        Article a = new Article();
        a.setTitle(title);
        a.setCategory(category);
        a.setSummary(summary);
        a.setBody(body + "\n\nThis is general guidance, not a substitute for advice from your own veterinarian or doctor.");
        a.setAuthorName("PawCare Editorial Team");
        articles.save(a);
    }
}
