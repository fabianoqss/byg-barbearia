package br.com.byg.barbershop.customer.services;

import br.com.byg.barbershop.common.exceptions.ConflictException;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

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

    @Test
    void shouldThrowConflictWithoutRevealingWhichFieldWhenEmailIsTaken() {
        var service = new CustomerService(customerRepository, passwordEncoder);
        given(customerRepository.findByEmailIgnoreCase("joao@email.com"))
                .willReturn(Optional.of(new Customer(1L, "João", "joao@email.com", "11900000000", "{bcrypt}hash")));

        assertThatThrownBy(() -> service.registerCustomer(
                new CustomerRequestDTO("João Silva", "joao@email.com", "11987654321", "securePassword123")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Já existe uma conta com esse e-mail ou telefone.");
        then(customerRepository).should(never()).save(any());
    }

    @Test
    void shouldThrowConflictWhenPhoneIsTaken() {
        var service = new CustomerService(customerRepository, passwordEncoder);
        given(customerRepository.findByPhone("11987654321"))
                .willReturn(Optional.of(new Customer(1L, "Outro", "outro@email.com", "11987654321", "{bcrypt}hash")));

        assertThatThrownBy(() -> service.registerCustomer(
                new CustomerRequestDTO("João Silva", "joao@email.com", "11987654321", "securePassword123")))
                .isInstanceOf(ConflictException.class);
        then(customerRepository).should(never()).save(any());
    }
}
