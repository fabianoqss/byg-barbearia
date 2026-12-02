package br.com.byg.barbershop.customer.services;

import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.customer.dto.request.CustomerRequestDTO;
import br.com.byg.barbershop.customer.dto.response.CustomerResponseDTO;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public CustomerResponseDTO registerCustomer(CustomerRequestDTO dto) {
        if (customerRepository.findByEmailIgnoreCase(dto.email()).isPresent()
                || customerRepository.findByPhone(dto.phone()).isPresent()) {
            throw new ConflictException("Já existe uma conta com esse e-mail ou telefone.");
        }
        Customer customer = new Customer();

        dtoToEntity(customer, dto);

        Customer savedCustomer = customerRepository.save(customer);
        return new CustomerResponseDTO(savedCustomer);
    }

    private void dtoToEntity(Customer customer, CustomerRequestDTO dto) {
        customer.setName(dto.name());
        customer.setEmail(dto.email());
        customer.setPhone(dto.phone());
        customer.setPassword(passwordEncoder.encode(dto.password()));
    }
}
