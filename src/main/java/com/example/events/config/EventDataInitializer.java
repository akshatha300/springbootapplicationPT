package com.example.events.config;

import com.example.events.entity.AppUser;
import com.example.events.entity.Event;
import com.example.events.entity.Role;
import com.example.events.repository.EventRepository;
import com.example.events.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Configuration
public class EventDataInitializer {
    @Bean
    CommandLineRunner seedEvents(EventRepository events, UserRepository users, PasswordEncoder encoder) {
        return args -> {
            if (events.count() > 0) return;

            AppUser organizer = users.findByEmailIgnoreCase("community@gather.local").orElseGet(() ->
                users.save(new AppUser("community@gather.local", encoder.encode(UUID.randomUUID() + UUID.randomUUID().toString()), "Gather Community", Role.ORGANIZER)));

            Instant now = Instant.now().truncatedTo(ChronoUnit.MINUTES);
            events.saveAll(List.of(
                new Event("Sunrise Run Club", "An easy-paced morning loop, fresh air, and coffee with the crew after. All paces welcome.", "Cubbon Park, Bengaluru", now.plus(2, ChronoUnit.DAYS).plus(3, ChronoUnit.HOURS), now.plus(2, ChronoUnit.DAYS).plus(4, ChronoUnit.HOURS), 24, organizer),
                new Event("Sunday Supper Club", "Bring one dish, meet a few new neighbors, and share a long, no-rush dinner together.", "The Courtyard Kitchen, Bengaluru", now.plus(4, ChronoUnit.DAYS).plus(12, ChronoUnit.HOURS), now.plus(4, ChronoUnit.DAYS).plus(15, ChronoUnit.HOURS), 16, organizer),
                new Event("Sketchbook Social", "A relaxed afternoon of drawing, swapping ideas, and making something just for fun. Materials provided.", "Rangoli Art Center, Bengaluru", now.plus(6, ChronoUnit.DAYS).plus(9, ChronoUnit.HOURS), now.plus(6, ChronoUnit.DAYS).plus(11, ChronoUnit.HOURS), 20, organizer),
                new Event("Code & Coffee", "Pair up on a tiny creative coding project, share what you are learning, and enjoy excellent coffee.", "Third Wave Coffee, Indiranagar", now.plus(8, ChronoUnit.DAYS).plus(10, ChronoUnit.HOURS), now.plus(8, ChronoUnit.DAYS).plus(12, ChronoUnit.HOURS), 18, organizer),
                new Event("Neighborhood Plant Swap", "Bring a cutting or small plant to trade, pick up a growing tip, and meet fellow plant people.", "Lalbagh Botanical Garden, Bengaluru", now.plus(11, ChronoUnit.DAYS).plus(4, ChronoUnit.HOURS), now.plus(11, ChronoUnit.DAYS).plus(6, ChronoUnit.HOURS), 30, organizer)
            ));
        };
    }
}
