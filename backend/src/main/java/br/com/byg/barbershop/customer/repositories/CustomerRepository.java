package br.com.byg.barbershop.customer.repositories;

import br.com.byg.barbershop.customer.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
}
