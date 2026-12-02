package br.com.byg.barbershop.appointment.services;

import br.com.byg.barbershop.appointment.dto.request.AppointmentRequestDTO;
import br.com.byg.barbershop.appointment.dto.response.AppointmentResponseDTO;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.repositories.AppointmentRepository;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final String BARBER_OVERLAP_CONSTRAINT = "ex_appointment_barber_overlap";
    private static final String CUSTOMER_OVERLAP_CONSTRAINT = "ex_appointment_customer_overlap";

    private final AppointmentRepository appointmentRepository;
    private final CustomerRepository customerRepository;
    private final BarberRepository barberRepository;
    private final OfferingRepository offeringRepository;
    private final Clock clock;

    @Transactional
    public AppointmentResponseDTO createAppointment(Long customerId, AppointmentRequestDTO appointmentRequestDTO) {
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
        Barber barber = barberRepository.findByIdForUpdate(appointmentRequestDTO.barberId())
                .orElseThrow(() -> new ResourceNotFoundException("Barbeiro não encontrado."));
        Offering offering = offeringRepository.findById(appointmentRequestDTO.offeringId())
                .filter(Offering::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado."));

        Appointment appointment = Appointment.schedule(customer, barber, offering,
                appointmentRequestDTO.startAt().toInstant(), Instant.now(clock));
        try {
            appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw translateOverlap(ex);
        }
        return new AppointmentResponseDTO(appointment);
    }

    private static RuntimeException translateOverlap(DataIntegrityViolationException ex) {
        String message = String.valueOf(ex.getMostSpecificCause().getMessage());
        if (message.contains(BARBER_OVERLAP_CONSTRAINT)) {
            return new ConflictException("Esse horário não está mais disponível com esse barbeiro.");
        }
        if (message.contains(CUSTOMER_OVERLAP_CONSTRAINT)) {
            return new ConflictException("Você já tem um agendamento nesse horário.");
        }
        return ex;
    }
}
