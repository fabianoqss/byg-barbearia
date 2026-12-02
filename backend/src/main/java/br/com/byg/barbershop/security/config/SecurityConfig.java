
package br.com.byg.barbershop.security.config;

import br.com.byg.barbershop.security.handlers.LoginFailureHandler;
import br.com.byg.barbershop.security.handlers.LoginSuccessHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            LoginSuccessHandler loginSuccessHandler,
            LoginFailureHandler loginFailureHandler,
            @Value("${byg.security.remember-me.key}") String rememberMeKey) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/customers").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/offerings").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/barbers").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/barbers/*/availability").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/business-hours").permitAll()
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers("/api/offerings/**").hasRole("BARBER")
                        .requestMatchers(HttpMethod.POST, "/api/appointments").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/appointments/me").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/appointments/barber").hasRole("BARBER")
                        .requestMatchers("/api/barbers/**").hasRole("BARBER")
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                .formLogin(form -> form
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler(loginSuccessHandler)
                        .failureHandler(loginFailureHandler))
                .rememberMe(rememberMe -> rememberMe.key(rememberMeKey))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
