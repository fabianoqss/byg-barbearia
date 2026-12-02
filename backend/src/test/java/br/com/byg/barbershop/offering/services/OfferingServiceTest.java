package br.com.byg.barbershop.offering.services;

import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.offering.dto.request.OfferingRequestDTO;
import br.com.byg.barbershop.offering.dto.response.OfferingResponseDTO;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class OfferingServiceTest {

    private static final BigDecimal PRICE = new BigDecimal("45.00");

    @Mock
    private OfferingRepository offeringRepository;

    @InjectMocks
    private OfferingService offeringService;

    @Captor
    private ArgumentCaptor<Offering> offeringCaptor;

    @Test
    void shouldReturnActiveOfferingsWhenListing() {
        given(offeringRepository.findByActiveTrueOrderByNameAsc())
                .willReturn(List.of(new Offering(1L, "Corte", 30, PRICE, true)));

        assertThat(offeringService.listActiveOfferings())
                .containsExactly(new OfferingResponseDTO(1L, "Corte", 30, PRICE));
    }

    @Test
    void shouldSaveActiveOfferingWithTrimmedNameWhenCreating() {
        given(offeringRepository.existsByNameIgnoreCase("Corte")).willReturn(false);
        given(offeringRepository.save(any(Offering.class))).willAnswer(invocation -> {
            Offering offering = invocation.getArgument(0);
            offering.setId(1L);
            return offering;
        });

        OfferingResponseDTO response = offeringService.createOffering(new OfferingRequestDTO("  Corte ", 30, PRICE));

        then(offeringRepository).should().save(offeringCaptor.capture());
        Offering saved = offeringCaptor.getValue();
        assertThat(saved.getName()).isEqualTo("Corte");
        assertThat(saved.isActive()).isTrue();
        assertThat(response).isEqualTo(new OfferingResponseDTO(1L, "Corte", 30, PRICE));
    }

    @Test
    void shouldThrowConflictWhenCreatingOfferingWithExistingName() {
        given(offeringRepository.existsByNameIgnoreCase("Corte")).willReturn(true);

        assertThatThrownBy(() -> offeringService.createOffering(new OfferingRequestDTO("Corte", 30, PRICE)))
                .isInstanceOf(ConflictException.class);

        then(offeringRepository).should(never()).save(any());
    }

    @Test
    void shouldUpdateFieldsWhenOfferingExistsAndNameIsAvailable() {
        Offering offering = new Offering(1L, "Corte", 30, PRICE, true);
        given(offeringRepository.findById(1L)).willReturn(Optional.of(offering));
        given(offeringRepository.existsByNameIgnoreCaseAndIdNot("Corte degradê", 1L)).willReturn(false);

        OfferingResponseDTO response = offeringService.updateOffering(1L,
                new OfferingRequestDTO("Corte degradê", 40, new BigDecimal("50.00")));

        assertThat(response).isEqualTo(new OfferingResponseDTO(1L, "Corte degradê", 40, new BigDecimal("50.00")));
        assertThat(offering.getDurationMinutes()).isEqualTo(40);
    }

    @Test
    void shouldThrowConflictWhenUpdatingToNameOfAnotherOffering() {
        given(offeringRepository.findById(1L)).willReturn(Optional.of(new Offering(1L, "Corte", 30, PRICE, true)));
        given(offeringRepository.existsByNameIgnoreCaseAndIdNot("Barba", 1L)).willReturn(true);

        assertThatThrownBy(() -> offeringService.updateOffering(1L, new OfferingRequestDTO("Barba", 30, PRICE)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldThrowNotFoundWhenUpdatingInactiveOffering() {
        given(offeringRepository.findById(1L)).willReturn(Optional.of(new Offering(1L, "Corte", 30, PRICE, false)));

        assertThatThrownBy(() -> offeringService.updateOffering(1L, new OfferingRequestDTO("Corte", 30, PRICE)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldMarkOfferingInactiveWhenDeactivating() {
        Offering offering = new Offering(1L, "Corte", 30, PRICE, true);
        given(offeringRepository.findById(1L)).willReturn(Optional.of(offering));

        offeringService.deactivateOffering(1L);

        assertThat(offering.isActive()).isFalse();
    }

    @Test
    void shouldThrowNotFoundWhenDeactivatingMissingOffering() {
        given(offeringRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> offeringService.deactivateOffering(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
