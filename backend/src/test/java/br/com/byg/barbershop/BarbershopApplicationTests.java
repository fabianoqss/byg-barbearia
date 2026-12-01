package br.com.byg.barbershop;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "byg.security.remember-me.key=test-key")
class BarbershopApplicationTests {

	@Test
	void contextLoads() {
	}

}
