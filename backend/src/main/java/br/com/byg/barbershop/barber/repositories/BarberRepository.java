package br.com.byg.barbershop.barber.repositories;

import br.com.byg.barbershop.barber.entities.Barber;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BarberRepository extends JpaRepository<Barber, Long> {

    Optional<Barber> findByEmailIgnoreCase(String email);

    Optional<Barber> findByPhone(String phone);
}
