package br.com.byg.barbershop.barber.repositories;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.barber.entities.Barber;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = NONE)
class BarberRepositoryTest {

    @Autowired
    private BarberRepository barberRepository;

    @Test
    void shouldFindBarberByUppercaseEmail() {
        var saved = barberRepository.saveAndFlush(barber("ana@example.com", "11912345678", "52998224725"));

        assertThat(barberRepository.findByEmailIgnoreCase("ANA@EXAMPLE.COM"))
                .map(Barber::getId)
                .contains(saved.getId());
    }

    @Test
    void shouldRejectDuplicateEmailRegardlessOfCase() {
        barberRepository.saveAndFlush(barber("ana@example.com", "11912345678", "52998224725"));

        assertThatThrownBy(() -> barberRepository.saveAndFlush(
                barber("ANA@EXAMPLE.COM", "11912345679", "11144477735")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectDuplicatePhone() {
        barberRepository.saveAndFlush(barber("ana@example.com", "11912345678", "52998224725"));

        assertThatThrownBy(() -> barberRepository.saveAndFlush(
                barber("maria@example.com", "11912345678", "11144477735")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectDuplicateCpf() {
        barberRepository.saveAndFlush(barber("ana@example.com", "11912345678", "52998224725"));

        assertThatThrownBy(() -> barberRepository.saveAndFlush(
                barber("maria@example.com", "11912345679", "52998224725")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static Barber barber(String email, String phone, String cpf) {
        return new Barber(null, "Ana Souza", email, phone, cpf, LocalDate.of(1990, 5, 20), "{bcrypt}barberHash");
    }
}
