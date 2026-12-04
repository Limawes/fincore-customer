package br.com.fincore.customer.infrastructure.persistance.repository;

import br.com.fincore.customer.infrastructure.persistance.entity.CustomerJpaEntity;
import br.com.fincore.customer.domain.model.CpfHashScheme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataCustomerRepository extends JpaRepository<CustomerJpaEntity, UUID> {
    boolean existsByCpfHash(String hash);
    boolean existsByCpfHashAndCpfHashScheme(String hash, CpfHashScheme cpfHashScheme);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, UUID id);
}
