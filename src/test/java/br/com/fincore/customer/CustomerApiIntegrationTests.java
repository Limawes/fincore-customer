package br.com.fincore.customer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
class CustomerApiIntegrationTests {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("fincore")
            .withUsername("fincore")
            .withPassword("fincore");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void clearCustomers() {
        jdbcTemplate.update("DELETE FROM customers");
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("DB_URL", POSTGRES::getJdbcUrl);
        registry.add("DB_USERNAME", POSTGRES::getUsername);
        registry.add("DB_PASSWORD", POSTGRES::getPassword);
        registry.add("CUSTOMER_CPF_PEPPER", () -> "integration-test-cpf-pepper-32-bytes");
    }

    @Test
    void createsAndReadsCustomerWithPersistedIdentityAndMaskedCpf() throws Exception {
        String response = mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "529.982.247-25",
                                  "fullName": "Ada Lovelace",
                                  "email": " ADA@example.com "
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.cpfLast4").value("4725"))
                .andExpect(jsonPath("$.cpf").doesNotExist())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode created = objectMapper.readTree(response);
        String id = created.get("id").asText();
        String createdAt = created.get("createdAt").asText();
        String updatedAt = created.get("updatedAt").asText();

        mockMvc.perform(get("/api/customer/v1.0/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("ada@example.com"))
                .andExpect(jsonPath("$.cpfLast4").value("4725"))
                .andExpect(jsonPath("$.createdAt").value(createdAt))
                .andExpect(jsonPath("$.updatedAt").value(updatedAt));
    }

    @Test
    void storesOnlyPepperedCpfHmac() throws Exception {
        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "529.982.247-25",
                                  "fullName": "Ada Lovelace",
                                  "email": "ada@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpfLast4").value("4725"))
                .andExpect(jsonPath("$.cpf").doesNotExist());

        String storedHash = jdbcTemplate.queryForObject(
                "SELECT cpf_hash FROM customers",
                String.class
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                "d7fcfe954be6b0af5b5f51a5e7d6d3f6b6435333bc3205d6d367d967c4570226",
                storedHash
        );
    }

    @Test
    void rejectsDuplicateCpfAndEmailAfterNormalization() throws Exception {
        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "529.982.247-25",
                                  "fullName": "Ada Lovelace",
                                  "email": " ADA@example.com "
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "52998224725",
                                  "fullName": "Another Customer",
                                  "email": "another@example.com"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "111.444.777-35",
                                  "fullName": "Another Customer",
                                  "email": "ada@EXAMPLE.com"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidCpfAndInvalidRequiredFields() throws Exception {
        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "529x98224725",
                                  "fullName": "Ada Lovelace",
                                  "email": "ada@example.com"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "111.111.111-11",
                                  "fullName": "Ada Lovelace",
                                  "email": "ada@example.com"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "",
                                  "fullName": " ",
                                  "email": "not-an-email"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void concurrentRequestsCannotCreateDuplicateCustomers() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> createCustomerAfter(start));
            var second = executor.submit(() -> createCustomerAfter(start));
            start.countDown();

            Set<Integer> statuses = Set.of(first.get(), second.get());
            org.junit.jupiter.api.Assertions.assertEquals(Set.of(201, 409), statuses);
        }
    }

    @Test
    void concurrentRequestsCannotCreateDuplicateEmails() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() ->
                    createCustomerAfter(start, "529.982.247-25", "ada@example.com"));
            var second = executor.submit(() ->
                    createCustomerAfter(start, "111.444.777-35", "ada@example.com"));
            start.countDown();

            Set<Integer> statuses = Set.of(first.get(), second.get());
            org.junit.jupiter.api.Assertions.assertEquals(Set.of(201, 409), statuses);
        }
    }

    @Test
    void updatesCustomerAndExposesBlockedLifecycleState() throws Exception {
        String response = mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "529.982.247-25",
                                  "fullName": "Ada Lovelace",
                                  "email": "ada@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode created = objectMapper.readTree(response);
        String id = created.get("id").asText();
        String createdAt = created.get("createdAt").asText();
        String originalUpdatedAt = created.get("updatedAt").asText();

        String updateResponse = mockMvc.perform(put("/api/customer/v1.0/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Ada Byron",
                                  "email": " ADA@EXAMPLE.COM "
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.fullName").value("Ada Byron"))
                .andExpect(jsonPath("$.email").value("ada@example.com"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").value(createdAt))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String updatedAt = objectMapper.readTree(updateResponse).get("updatedAt").asText();
        org.junit.jupiter.api.Assertions.assertNotEquals(originalUpdatedAt, updatedAt);

        String blockResponse = mockMvc.perform(patch("/api/customer/v1.0/{id}/block", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String blockedUpdatedAt = objectMapper.readTree(blockResponse).get("updatedAt").asText();

        mockMvc.perform(get("/api/customer/v1.0/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ada Byron"))
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andExpect(jsonPath("$.createdAt").value(createdAt))
                .andExpect(jsonPath("$.updatedAt").value(blockedUpdatedAt));
    }

    @Test
    void neverLogsRawCpf(CapturedOutput output) throws Exception {
        mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpf": "529.982.247-25",
                                  "fullName": "Ada Lovelace",
                                  "email": "ada@example.com"
                                }
                                """))
                .andExpect(status().isCreated());

        org.junit.jupiter.api.Assertions.assertFalse(output.getAll().contains("529.982.247-25"));
        org.junit.jupiter.api.Assertions.assertFalse(output.getAll().contains("52998224725"));
    }

    private int createCustomerAfter(CountDownLatch start) throws Exception {
        return createCustomerAfter(start, "529.982.247-25", "ada@example.com");
    }

    private int createCustomerAfter(CountDownLatch start, String cpf, String email) throws Exception {
        start.await();
        return mockMvc.perform(post("/api/customer/v1.0/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of(
                                        "cpf", cpf,
                                        "fullName", "Ada Lovelace",
                                        "email", email
                                )
                        )))
                .andReturn()
                .getResponse()
                .getStatus();
    }
}
