package br.com.byg.barbershop.barber.repositories;

import br.com.byg.barbershop.barber.entities.Barber;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface BarberRepository extends JpaRepository<Barber, Long> {

    Optional<Barber> findByEmailIgnoreCase(String email);

    Optional<Barber> findByPhone(String phone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Barber e where e.id = :id")
    Optional<Barber> findByIdForUpdate(Long id);
}
