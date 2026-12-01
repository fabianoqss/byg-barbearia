package br.com.byg.barbershop.customer.provider;

import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class CustomerUserProviderTest {

    @Mock
    private CustomerRepository customerRepository;

    @Test
    void shouldMapAuthenticatedCustomerWhenLoginIsAnEmailWithSpacesAndUppercase() {
        var provider = new CustomerUserProvider(customerRepository);
        var customer = new Customer(1L, "João Silva", "joao@email.com", "11987654321", "{bcrypt}customerHash");
        given(customerRepository.findByEmailIgnoreCase("JOAO@EMAIL.COM")).willReturn(Optional.of(customer));

        var result = provider.findByLogin("  JOAO@EMAIL.COM  ");

        assertThat(result).hasValueSatisfying(user -> {
            assertThat(user.getId()).isEqualTo(1L);
            assertThat(user.getName()).isEqualTo("João Silva");
            assertThat(user.getEmail()).isEqualTo("joao@email.com");
            assertThat(user.getRole()).isEqualTo(Role.CUSTOMER);
            assertThat(user.getPassword()).isEqualTo("{bcrypt}customerHash");
        });
        then(customerRepository).should().findByEmailIgnoreCase("JOAO@EMAIL.COM");
        then(customerRepository).shouldHaveNoMoreInteractions();
    }

    @Test
    void shouldFindCustomerByDigitsWhenLoginIsAFormattedPhone() {
        var provider = new CustomerUserProvider(customerRepository);
        var customer = new Customer(1L, "João Silva", "joao@email.com", "11987654321", "{bcrypt}customerHash");
        given(customerRepository.findByPhone("11987654321")).willReturn(Optional.of(customer));

        var result = provider.findByLogin("(11) 98765-4321");

        assertThat(result).isPresent();
        then(customerRepository).should().findByPhone("11987654321");
        then(customerRepository).shouldHaveNoMoreInteractions();
    }

    @Test
    void shouldReturnEmptyWhenCustomerIsNotFound() {
        var provider = new CustomerUserProvider(customerRepository);
        given(customerRepository.findByEmailIgnoreCase("missing@email.com")).willReturn(Optional.empty());

        assertThat(provider.findByLogin("missing@email.com")).isEmpty();

        then(customerRepository).should().findByEmailIgnoreCase("missing@email.com");
        then(customerRepository).shouldHaveNoMoreInteractions();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " \t\n ")
    void shouldSkipRepositoryWhenLoginIsNullOrBlank(String login) {
        var provider = new CustomerUserProvider(customerRepository);

        assertThat(provider.findByLogin(login)).isEmpty();

        then(customerRepository).shouldHaveNoInteractions();
    }
}
