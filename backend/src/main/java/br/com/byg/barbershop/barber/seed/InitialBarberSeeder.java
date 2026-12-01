package br.com.byg.barbershop.barber.seed;

import br.com.byg.barbershop.barber.config.InitialBarberProperties;
import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.barber.services.BarberService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(InitialBarberProperties.class)
public class InitialBarberSeeder implements ApplicationRunner {

    private final InitialBarberProperties properties;
    private final BarberRepository barberRepository;
    private final BarberService barberService;
    private final Validator validator;

    @Override
    public void run(ApplicationArguments args) {
        if (barberRepository.count() > 0) {
            log.debug("Barber already registered; skipping initial barber seed");
            return;
        }
        if (!properties.isConfigured()) {
            log.warn("No barber registered and byg.barber.initial.* is not configured; barber login is unavailable");
            return;
        }

        BarberRequestDTO request = properties.toRequest();
        Set<ConstraintViolation<BarberRequestDTO>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new IllegalStateException("Invalid initial barber configuration (byg.barber.initial.*): "
                    + describe(violations));
        }

        barberService.registerBarber(request);
        log.info("Initial barber created; remove BYG_BARBER_PASSWORD from the environment");
    }

    private static String describe(Set<ConstraintViolation<BarberRequestDTO>> violations) {
        return violations.stream()
                .sorted(Comparator.comparing(violation -> violation.getPropertyPath().toString()))
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
    }
}
