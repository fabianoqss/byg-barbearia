package br.com.byg.barbershop.offering.services;

import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.offering.dto.request.OfferingRequestDTO;
import br.com.byg.barbershop.offering.dto.response.OfferingResponseDTO;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OfferingService {

    private static final String DUPLICATE_NAME_MESSAGE = "Já existe um serviço com esse nome.";

    private final OfferingRepository offeringRepository;

    @Transactional(readOnly = true)
    public List<OfferingResponseDTO> listActiveOfferings() {
        return offeringRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(OfferingResponseDTO::new)
                .toList();
    }

    @Transactional
    public OfferingResponseDTO createOffering(OfferingRequestDTO offeringRequestDTO) {
        String name = offeringRequestDTO.name().strip();
        if (offeringRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        Offering offering = new Offering();
        offering.setActive(true);
        dtoToEntity(offering, offeringRequestDTO, name);
        offeringRepository.save(offering);
        return new OfferingResponseDTO(offering);
    }

    @Transactional
    public OfferingResponseDTO updateOffering(Long id, OfferingRequestDTO offeringRequestDTO) {
        Offering offering = findActiveOffering(id);
        String name = offeringRequestDTO.name().strip();
        if (offeringRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        dtoToEntity(offering, offeringRequestDTO, name);
        return new OfferingResponseDTO(offering);
    }

    @Transactional
    public void deactivateOffering(Long id) {
        findActiveOffering(id).setActive(false);
    }

    private Offering findActiveOffering(Long id) {
        return offeringRepository.findById(id)
                .filter(Offering::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado."));
    }

    private void dtoToEntity(Offering offering, OfferingRequestDTO offeringRequestDTO, String name) {
        offering.setName(name);
        offering.setDurationMinutes(offeringRequestDTO.durationMinutes());
        offering.setPrice(offeringRequestDTO.price());
    }
}
