package br.com.byg.barbershop.offering.repositories;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.offering.entities.Offering;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = NONE)
class OfferingRepositoryTest {

    @Autowired
    private OfferingRepository offeringRepository;

    @Test
    void shouldListOnlyActiveOfferingsOrderedByName() {
        offeringRepository.saveAndFlush(offering("Corte", 30, "45.00", true));
        offeringRepository.saveAndFlush(offering("Barba", 20, "30.00", true));
        offeringRepository.saveAndFlush(offering("Pigmentação", 40, "60.00", false));

        assertThat(offeringRepository.findByActiveTrueOrderByNameAsc())
                .extracting(Offering::getName)
                .containsExactly("Barba", "Corte");
    }

    @Test
    void shouldRejectDuplicateNameRegardlessOfCase() {
        offeringRepository.saveAndFlush(offering("Corte", 30, "45.00", true));

        assertThatThrownBy(() -> offeringRepository.saveAndFlush(offering("CORTE", 40, "50.00", true)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectDurationOutsideAllowedRange() {
        assertThatThrownBy(() -> offeringRepository.saveAndFlush(offering("Corte", 4, "45.00", true)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNegativePrice() {
        assertThatThrownBy(() -> offeringRepository.saveAndFlush(offering("Corte", 30, "-1.00", true)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldDetectDuplicateNameIgnoringCaseExceptForTheSameOffering() {
        Offering saved = offeringRepository.saveAndFlush(offering("Corte", 30, "45.00", true));

        assertThat(offeringRepository.existsByNameIgnoreCase("corte")).isTrue();
        assertThat(offeringRepository.existsByNameIgnoreCaseAndIdNot("CORTE", saved.getId())).isFalse();
        assertThat(offeringRepository.existsByNameIgnoreCaseAndIdNot("CORTE", saved.getId() + 1)).isTrue();
    }

    private static Offering offering(String name, int durationMinutes, String price, boolean active) {
        return new Offering(null, name, durationMinutes, new BigDecimal(price), active);
    }
}
