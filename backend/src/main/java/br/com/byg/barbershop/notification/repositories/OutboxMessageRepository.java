package br.com.byg.barbershop.notification.repositories;

import br.com.byg.barbershop.notification.entities.OutboxMessage;
import br.com.byg.barbershop.notification.enums.MessageKind;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, Long> {

    @Query("""
            select m.id from OutboxMessage m
            where m.status = br.com.byg.barbershop.notification.enums.OutboxStatus.PENDING
              and m.sendAfter <= :now
            order by m.sendAfter
            """)
    List<Long> findDueIds(Instant now, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select m from OutboxMessage m where m.id = :id")
    Optional<OutboxMessage> findByIdForDelivery(Long id);

    @Query("""
            select m from OutboxMessage m
            where m.appointmentId = :appointmentId and m.kind = :kind
              and m.status = br.com.byg.barbershop.notification.enums.OutboxStatus.PENDING
            """)
    List<OutboxMessage> findPendingByAppointmentIdAndKind(Long appointmentId, MessageKind kind);
}
