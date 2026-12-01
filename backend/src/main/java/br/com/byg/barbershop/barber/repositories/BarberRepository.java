package br.com.byg.barbershop.barber.repositories;

import br.com.byg.barbershop.barber.entities.Barber;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BarberRepository extends JpaRepository<Barber, Long> {

}
