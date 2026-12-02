package br.com.byg.barbershop.barber.services;

import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import br.com.byg.barbershop.barber.dto.response.BarberResponseDTO;
import br.com.byg.barbershop.barber.dto.response.BarberSummaryResponseDTO;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BarberService {


    private final BarberRepository barberRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<BarberSummaryResponseDTO> listBarbers() {
        return barberRepository.findAll(Sort.by("name")).stream()
                .map(BarberSummaryResponseDTO::new)
                .toList();
    }

    @Transactional
    public BarberResponseDTO registerBarber(BarberRequestDTO barberRequestDTO){
        Barber barber = new Barber();
        dtoToEntity(barber, barberRequestDTO);
        barberRepository.save(barber);
        return new BarberResponseDTO(barber);
    }



    private void dtoToEntity(Barber barber, BarberRequestDTO barberRequestDTO){
        barber.setEmail(barberRequestDTO.email());
        barber.setPhone(barberRequestDTO.phone());
        barber.setCpf(barberRequestDTO.cpf());
        barber.setName(barberRequestDTO.name());
        barber.setBirthDate(barberRequestDTO.birthDate());
        barber.setPassword(passwordEncoder.encode(barberRequestDTO.password()));
    }

}
