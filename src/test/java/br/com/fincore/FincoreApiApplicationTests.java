package br.com.fincore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest
class FincoreApiApplicationTests {

	@Container
	static final PostgreSQLContainer<?> DATABASE = new PostgreSQLContainer<>("postgres:16-alpine")
			.withDatabaseName("fincore")
			.withUsername("fincore")
			.withPassword("fincore");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("DB_URL", DATABASE::getJdbcUrl);
		registry.add("DB_USERNAME", DATABASE::getUsername);
		registry.add("DB_PASSWORD", DATABASE::getPassword);
		registry.add("CUSTOMER_CPF_PEPPER", () -> "integration-test-cpf-pepper-32-bytes");
	}

	@Test
	void contextLoads() {
	}

}
