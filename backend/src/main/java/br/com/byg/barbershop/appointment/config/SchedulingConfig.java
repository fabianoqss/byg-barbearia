package br.com.byg.barbershop.appointment.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(BusinessHoursProperties.class)
public class SchedulingConfig {
}
