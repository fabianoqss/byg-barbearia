package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.appointment.config.BusinessHoursProperties;
import br.com.byg.barbershop.appointment.events.AppointmentCancelled;
import br.com.byg.barbershop.appointment.events.AppointmentCreated;
import br.com.byg.barbershop.notification.config.NotificationProperties;
import br.com.byg.barbershop.security.enums.Role;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class MessageTemplates {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("EEE, dd/MM 'às' HH:mm", PT_BR);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", PT_BR);

    private final NotificationProperties notificationProperties;
    private final BusinessHoursProperties businessHoursProperties;

    public MessageTemplates(NotificationProperties notificationProperties,
                            BusinessHoursProperties businessHoursProperties) {
        this.notificationProperties = notificationProperties;
        this.businessHoursProperties = businessHoursProperties;
    }

    public String welcome(String rawToken) {
        return """
                Olá! Aqui é a BYG Barbearia. ✂️

                Para agendar seu horário, acesse:
                %s/agendar?vincular=%s

                Entre ou crie sua conta pelo link: depois de agendar, a confirmação chega aqui no Telegram.
                O link vale por %d horas.""".formatted(notificationProperties.siteUrl(), rawToken,
                notificationProperties.linkTokenTtl().toHours());
    }

    public String channelLinked(String userName) {
        return "Pronto, %s! A partir de agora seus avisos da BYG Barbearia chegam por aqui."
                .formatted(firstName(userName));
    }

    public String confirmation(AppointmentCreated event) {
        return """
                ✅ Agendamento concluído!

                %s com %s
                %s

                Até lá! Se precisar cancelar, acesse %s/meus-agendamentos""".formatted(
                event.offeringName(), event.barberName(), dateTime(event.startAt()),
                notificationProperties.siteUrl());
    }

    public String reminder(AppointmentCreated event) {
        return "⏰ Lembrete: hoje às %s você tem %s com %s na BYG Barbearia. Te esperamos!"
                .formatted(time(event.startAt()), event.offeringName(), event.barberName());
    }

    public String customerCancellation(AppointmentCancelled event) {
        String byWhom = event.cancelledBy() == Role.BARBER ? " pela barbearia" : "";
        return """
                ❌ Seu agendamento foi cancelado%s.

                %s com %s
                %s

                Para marcar outro horário, acesse %s/agendar""".formatted(
                byWhom, event.offeringName(), event.barberName(), dateTime(event.startAt()),
                notificationProperties.siteUrl());
    }

    public String barberNewAppointment(AppointmentCreated event) {
        return "📅 Novo agendamento: %s — %s, %s.".formatted(
                event.customerName(), event.offeringName(), dateTime(event.startAt()));
    }

    public String barberAppointmentCancelled(AppointmentCancelled event) {
        return "❌ Cancelado: %s — %s, %s.".formatted(
                event.customerName(), event.offeringName(), dateTime(event.startAt()));
    }

    private String dateTime(Instant instant) {
        return DATE_TIME.format(instant.atZone(businessHoursProperties.zoneId()));
    }

    private String time(Instant instant) {
        return TIME.format(instant.atZone(businessHoursProperties.zoneId()));
    }

    private static String firstName(String name) {
        return name.strip().split("\\s+", 2)[0];
    }
}
