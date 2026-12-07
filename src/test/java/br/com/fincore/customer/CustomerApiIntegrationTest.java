package br.com.fincore.customer;

import br.com.fincore.customer.domain.model.CustomerStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(CustomerApiIntegrationTest.TestSecurityConfiguration.class)
class CustomerApiIntegrationTest {

    private static final String CPF_PEPPER = "test-customer-cpf-pepper-for-tests";
    private static final String VALID_CPF = "529.982.247-25";
    private static final String BASE_PATH = "/fincore/api/v1/customers";

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("DB_URL", POSTGRES::getJdbcUrl);
        registry.add("DB_USERNAME", POSTGRES::getUsername);
        registry.add("DB_PASSWORD", POSTGRES::getPassword);
        registry.add("CUSTOMER_CPF_PEPPER", () -> CPF_PEPPER);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void clearCustomers() {
        jdbcTemplate.update("DELETE FROM customers");
    }

    @Test
    void createsAndReadsCustomerUsingPersistedValuesWithoutReturningRawCpf() throws Exception {
        HttpResponse<String> response = send("POST", "", customerRequest(
                VALID_CPF, "  Ada Lovelace  ", "ADA@Example.com"));

        assertEquals(201, response.statusCode());
        assertFalse(response.body().contains(VALID_CPF));
        assertFalse(response.body().contains("cpfHash"));

        JsonNode json = objectMapper.readTree(response.body());
        CustomerResponse created = objectMapper.treeToValue(json, CustomerResponse.class);
        assertEquals("4725", created.cpfLast4());
        assertEquals("Ada Lovelace", created.fullName());
        assertEquals("ada@example.com", created.email());
        assertEquals(CustomerStatus.ACTIVE.name(), created.status());
        assertEquals(created.createdAt(), created.updatedAt());

        String[] storedCpf = jdbcTemplate.queryForObject(
                "SELECT cpf_hash, cpf_hash_scheme FROM customers WHERE id = ?",
                (resultSet, rowNum) -> new String[]{
                        resultSet.getString("cpf_hash"),
                        resultSet.getString("cpf_hash_scheme")
                },
                created.id());
        assertEquals("0bcd801bc872ecfedeaaa4d05c27f020fe7e42c9800c80a6cbecc9d27ad2be3f",
                storedCpf[0]);
        assertEquals("HMAC_SHA256", storedCpf[1]);

        CustomerResponse fetched = objectMapper.readValue(
                send("GET", "/" + created.id(), null).body(), CustomerResponse.class);
        assertEquals(created, fetched);
    }

    @Test
    void rejectsNormalizedCpfAndEmailDuplicates() throws Exception {
        assertEquals(201, create(VALID_CPF, "First", "person@example.com").statusCode());

        assertEquals(409, create("52998224725", "Second", "another@example.com").statusCode());
        assertEquals(409, create("111.444.777-35", "Third", " PERSON@EXAMPLE.COM ").statusCode());
    }

    @Test
    void normalizesWhitespaceAroundCpfBeforeValidationAndUniquenessCheck() throws Exception {
        assertEquals(201, create(" 529.982.247-25 ", "Whitespace CPF", "whitespace@example.com").statusCode());
        assertEquals(409, create("52998224725", "Duplicate CPF", "duplicate-cpf@example.com").statusCode());
    }

    @Test
    void databaseUniquenessRejectsConcurrentDuplicateCpfRequests() throws Exception {
        assertConcurrentConflict(VALID_CPF, "one@example.com", "52998224725", "two@example.com");
    }

    @Test
    void databaseUniquenessRejectsConcurrentDuplicateEmailRequests() throws Exception {
        assertConcurrentConflict(VALID_CPF, "shared@example.com",
                "111.444.777-35", " SHARED@EXAMPLE.COM ");
    }

    @Test
    void marksLegacyDigestsAndContinuesRejectingTheirCpf() throws Exception {
        UUID legacyId = UUID.randomUUID();
        Instant createdAt = Instant.now();
        jdbcTemplate.update("""
                INSERT INTO customers
                    (id, cpf_hash, cpf_last4, full_name, email, status, created_at, updated_at, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                legacyId,
                "7281dfb5e8becca0a1c5e77c1268baacb0f983572b8c204fd8df72b24175b231",
                "4725",
                "Legacy Customer",
                "legacy@example.com",
                "ACTIVE",
                Timestamp.from(createdAt),
                Timestamp.from(createdAt),
                0L);

        assertEquals("LEGACY_SHA256", jdbcTemplate.queryForObject(
                "SELECT cpf_hash_scheme FROM customers WHERE id = ?",
                String.class,
                legacyId));
        assertEquals(409, create(VALID_CPF, "New Customer", "new@example.com").statusCode());
    }

    private void assertConcurrentConflict(String firstCpf, String firstEmail,
                                          String secondCpf, String secondEmail) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(
                    () -> concurrentCreate(ready, start, firstCpf, firstEmail));
            Future<Integer> second = executor.submit(
                    () -> concurrentCreate(ready, start, secondCpf, secondEmail));
            ready.await();
            start.countDown();

            List<Integer> statuses = new ArrayList<>(List.of(first.get(), second.get()));
            statuses.sort(Integer::compareTo);
            assertEquals(List.of(201, 409), statuses);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void updatesCustomerProfileAndStatusWithPersistedIdentityAndTimestamps() throws Exception {
        CustomerResponse created = objectMapper.readValue(
                create(VALID_CPF, "Ada Lovelace", "ada@example.com").body(), CustomerResponse.class);
        assertNotNull(created);

        HttpResponse<String> updatedResponse = send(
                "PUT", "/" + created.id(),
                new UpdateProfileRequest("Ada Byron", "ADA.BYRON@Example.com"));

        assertEquals(200, updatedResponse.statusCode());
        CustomerResponse updated = objectMapper.readValue(updatedResponse.body(), CustomerResponse.class);
        assertNotNull(updated);
        assertEquals(created.id(), updated.id());
        assertEquals(created.createdAt(), updated.createdAt());
        assertTrue(updated.updatedAt().compareTo(created.updatedAt()) >= 0);
        assertEquals("ada.byron@example.com", updated.email());
        assertEquals(updated, objectMapper.readValue(
                send("GET", "/" + created.id(), null).body(), CustomerResponse.class));

        HttpResponse<String> blockedResponse = send(
                "PUT", "/" + created.id() + "/status",
                new StatusRequest(CustomerStatus.BLOCKED));

        assertEquals(200, blockedResponse.statusCode());
        CustomerResponse blocked = objectMapper.readValue(blockedResponse.body(), CustomerResponse.class);
        assertEquals(CustomerStatus.BLOCKED.name(), blocked.status());
        assertEquals(CustomerStatus.BLOCKED.name(),
                objectMapper.readValue(send("GET", "/" + created.id(), null).body(),
                        CustomerResponse.class).status());

        HttpResponse<String> reactivatedResponse = send(
                "PUT", "/" + created.id() + "/status",
                new StatusRequest(CustomerStatus.ACTIVE));
        CustomerResponse reactivated = objectMapper.readValue(
                reactivatedResponse.body(), CustomerResponse.class);
        assertEquals(200, reactivatedResponse.statusCode());
        assertEquals(CustomerStatus.ACTIVE.name(), reactivated.status());
    }

    @Test
    void rejectsInvalidCpfAndRequiredFieldsWithoutEchoingTheCpf() throws Exception {
        String invalidCpf = "111.111.111-11";
        HttpResponse<String> invalidCpfResponse = send(
                "POST", "", customerRequest(invalidCpf, "Invalid", "invalid@example.com"));

        assertEquals(400, invalidCpfResponse.statusCode());
        assertFalse(invalidCpfResponse.body().contains(invalidCpf));

        HttpResponse<String> missingEmailResponse = send(
                "POST", "", customerRequest(VALID_CPF, "No email", ""));
        assertEquals(400, missingEmailResponse.statusCode());
    }

    private int concurrentCreate(CountDownLatch ready, CountDownLatch start,
                                 String cpf, String email) throws Exception {
        ready.countDown();
        start.await();
        return create(cpf, "Concurrent", email).statusCode();
    }

    private HttpResponse<String> create(String cpf, String fullName, String email) throws Exception {
        return send("POST", "", customerRequest(cpf, fullName, email));
    }

    private CustomerRequest customerRequest(String cpf, String fullName, String email) {
        return new CustomerRequest(cpf, fullName, email);
    }

    private HttpResponse<String> send(String method, String path, Object body)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url() + path))
                .header("Content-Type", "application/json");
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.method(method, HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String url() {
        return "http://localhost:" + port + BASE_PATH;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestSecurityConfiguration {
        @Bean
        @Order(0)
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            return http
                    .securityMatcher("/api/v1/customers/**")
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                    .build();
        }
    }

    record CustomerRequest(String cpf, String fullName, String email) {
    }

    record StatusRequest(CustomerStatus status) {
    }

    record UpdateProfileRequest(String fullName, String email) {
    }

    record CustomerResponse(
            UUID id,
            String cpfLast4,
            String fullName,
            String email,
            String status,
            Instant createdAt,
            Instant updatedAt) {
    }
}
