package br.com.byg.barbershop.appointment.services;

import br.com.byg.barbershop.appointment.dto.request.AppointmentRequestDTO;
import br.com.byg.barbershop.appointment.dto.response.AppointmentResponseDTO;
import br.com.byg.barbershop.appointment.dto.response.BarberAppointmentResponseDTO;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.events.AppointmentCancelled;
import br.com.byg.barbershop.appointment.events.AppointmentCreated;
import br.com.byg.barbershop.appointment.repositories.AppointmentRepository;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.common.exceptions.BusinessRuleException;
import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import br.com.byg.barbershop.security.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final String BARBER_OVERLAP_CONSTRAINT = "ex_appointment_barber_overlap";
    private static final String CUSTOMER_OVERLAP_CONSTRAINT = "ex_appointment_customer_overlap";

    private final AppointmentRepository appointmentRepository;
    private final CustomerRepository customerRepository;
    private final BarberRepository barberRepository;
    private final OfferingRepository offeringRepository;
    private final BusinessHoursService businessHoursService;
    private final ApplicationEventPublisher eventPublisher;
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

        Instant startAt = appointmentRequestDTO.startAt().toInstant();
        if (!businessHoursService.isBookable(startAt, offering.getDurationMinutes())) {
            throw new BusinessRuleException("Horário fora do expediente da barbearia.");
        }

        Appointment appointment = Appointment.schedule(customer, barber, offering, startAt, Instant.now(clock));
        try {
            appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw translateOverlap(ex);
        }
        eventPublisher.publishEvent(AppointmentCreated.of(appointment));
        return new AppointmentResponseDTO(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> listCustomerAppointments(Long customerId) {
        return appointmentRepository.findAllByCustomerIdWithBarber(customerId).stream()
                .map(AppointmentResponseDTO::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BarberAppointmentResponseDTO> listBarberAppointments(Long barberId, LocalDate date) {
        return appointmentRepository.findAllByBarberIdStartingBetween(barberId,
                        businessHoursService.startOfDay(date), businessHoursService.startOfDay(date.plusDays(1)))
                .stream()
                .map(BarberAppointmentResponseDTO::new)
                .toList();
    }

    @Transactional
    public void cancelAppointment(Long userId, Role role, Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .filter(found -> role == Role.BARBER || found.getCustomer().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Agendamento não encontrado."));
        if (!appointment.isScheduled()) {
            return;
        }
        Instant now = Instant.now(clock);
        if (!appointment.getStartAt().isAfter(now)) {
            throw new ConflictException("Não é possível cancelar um agendamento que já começou.");
        }
        appointment.cancel(now);
        eventPublisher.publishEvent(AppointmentCancelled.of(appointment, role));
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
