package br.com.byg.barbershop.customer.services;

import br.com.byg.barbershop.customer.dto.request.CustomerRequestDTO;
import br.com.byg.barbershop.customer.dto.response.CustomerResponseDTO;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Captor
    private ArgumentCaptor<Customer> customerCaptor;

    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void shouldStoreHashedPasswordAndOmitItFromResponseWhenRegisteringCustomer() {
        var service = new CustomerService(customerRepository, passwordEncoder);
        var request = new CustomerRequestDTO("João Silva", "joao@email.com", "11987654321", "securePassword123");
        given(customerRepository.save(any(Customer.class))).willAnswer(invocation -> {
            Customer customer = invocation.getArgument(0);
            customer.setId(1L);
            return customer;
        });

        CustomerResponseDTO response = service.registerCustomer(request);

        then(customerRepository).should().save(customerCaptor.capture());
        Customer saved = customerCaptor.getValue();
        assertThat(saved.getName()).isEqualTo(request.name());
        assertThat(saved.getEmail()).isEqualTo(request.email());
        assertThat(saved.getPhone()).isEqualTo(request.phone());
        assertThat(saved.getPassword()).isNotEqualTo(request.password()).startsWith("{bcrypt}");
        assertThat(passwordEncoder.matches(request.password(), saved.getPassword())).isTrue();

        assertThat(response).isEqualTo(new CustomerResponseDTO(1L, request.name(), request.email(), request.phone()));
        assertThat(jsonMapper.readTree(jsonMapper.writeValueAsString(response)).has("password")).isFalse();
    }
}
