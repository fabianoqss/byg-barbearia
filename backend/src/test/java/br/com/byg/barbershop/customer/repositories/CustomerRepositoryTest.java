package br.com.byg.barbershop.customer.repositories;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.customer.entities.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = NONE)
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void shouldFindCustomerByUppercaseEmail() {
        var saved = customerRepository.saveAndFlush(customer("joao@example.com", "11987654321"));

        assertThat(customerRepository.findByEmailIgnoreCase("JOAO@EXAMPLE.COM"))
                .map(Customer::getId)
                .contains(saved.getId());
    }

    @Test
    void shouldRejectDuplicateEmailRegardlessOfCase() {
        customerRepository.saveAndFlush(customer("joao@example.com", "11987654321"));

        assertThatThrownBy(() -> customerRepository.saveAndFlush(customer("JOAO@EXAMPLE.COM", "11987654322")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectDuplicatePhone() {
        customerRepository.saveAndFlush(customer("joao@example.com", "11987654321"));

        assertThatThrownBy(() -> customerRepository.saveAndFlush(customer("jose@example.com", "11987654321")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static Customer customer(String email, String phone) {
        return new Customer(null, "João Silva", email, phone, "{bcrypt}customerHash");
    }
}
