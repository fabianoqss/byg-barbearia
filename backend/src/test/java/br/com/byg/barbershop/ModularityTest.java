package br.com.byg.barbershop;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {

    @Test
    void shouldRespectModuleBoundariesWhenVerifyingApplication() {
        ApplicationModules.of(BarbershopApplication.class).verify();
    }
}
