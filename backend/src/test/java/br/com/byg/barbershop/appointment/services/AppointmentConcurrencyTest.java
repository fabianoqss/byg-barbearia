package br.com.byg.barbershop.appointment.services;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.appointment.dto.request.AppointmentRequestDTO;
import br.com.byg.barbershop.appointment.repositories.AppointmentRepository;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "byg.security.remember-me.key=test-key")
class AppointmentConcurrencyTest {

    private static final int CONCURRENT_REQUESTS = 8;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BarberRepository barberRepository;

    @Autowired
    private OfferingRepository offeringRepository;

    @AfterEach
    void tearDown() {
        appointmentRepository.deleteAll();
        offeringRepository.deleteAll();
        barberRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void shouldScheduleExactlyOneAppointmentWhenCustomersRaceForTheSameSlot() throws Exception {
        Barber barber = barberRepository.save(new Barber(null, "Rafael", "rafael@example.com", "11900000001",
                "52998224725", LocalDate.of(1988, 3, 14), "{bcrypt}hash"));
        Offering haircut = offeringRepository.save(new Offering(null, "Corte", 30, new BigDecimal("45.00"), true));
        List<Long> customerIds = IntStream.rangeClosed(1, CONCURRENT_REQUESTS)
                .mapToObj(i -> customerRepository.save(new Customer(null, "Cliente " + i, "cliente" + i + "@example.com",
                        "119100000%02d".formatted(i), "{bcrypt}hash")).getId())
                .toList();
        OffsetDateTime startAt = nextWeekdayAtTenAm();
        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS)) {
            List<Future<?>> results = customerIds.stream()
                    .map(customerId -> executor.submit((Callable<Object>) () -> {
                        start.await();
                        return appointmentService.createAppointment(customerId,
                                new AppointmentRequestDTO(barber.getId(), haircut.getId(), startAt));
                    }))
                    .<Future<?>>map(future -> future)
                    .toList();
            start.countDown();

            int succeeded = 0;
            int conflicts = 0;
            for (Future<?> result : results) {
                try {
                    result.get();
                    succeeded++;
                } catch (ExecutionException ex) {
                    assertThat(ex.getCause()).isInstanceOf(ConflictException.class);
                    conflicts++;
                }
            }

            assertThat(succeeded).isEqualTo(1);
            assertThat(conflicts).isEqualTo(CONCURRENT_REQUESTS - 1);
        }
        assertThat(appointmentRepository.count()).isEqualTo(1);
    }

    private static OffsetDateTime nextWeekdayAtTenAm() {
        ZoneId recife = ZoneId.of("America/Recife");
        LocalDate date = LocalDate.now(recife).plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date.atTime(LocalTime.of(10, 0)).atZone(recife).toOffsetDateTime();
    }
}
