package br.com.fincore.customer.domain.port;

import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.domain.model.CpfHashScheme;

import java.util.Optional;

public interface CustomerRepositoryPort {
    Customer save(Customer customer);
    Optional<Customer> findById(CustomerId id);
    boolean existsByCpfHash(String cpfHash);
    boolean existsByCpfHashAndCpfHashScheme(String cpfHash, CpfHashScheme cpfHashScheme);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, CustomerId customerId);
}
