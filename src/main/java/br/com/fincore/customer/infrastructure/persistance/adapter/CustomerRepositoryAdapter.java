package br.com.fincore.customer.infrastructure.persistance.adapter;

import br.com.fincore.customer.domain.port.CustomerRepositoryPort;
import br.com.fincore.customer.domain.model.CpfHashScheme;
import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.infrastructure.persistance.entity.CustomerJpaEntity;
import br.com.fincore.customer.infrastructure.persistance.mapper.CustomerPersistenceMapper;
import br.com.fincore.customer.infrastructure.persistance.repository.SpringDataCustomerRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class CustomerRepositoryAdapter implements CustomerRepositoryPort {

    private final SpringDataCustomerRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    public CustomerRepositoryAdapter(SpringDataCustomerRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Customer save(Customer customer) {
        CustomerJpaEntity entity = repository.findById(customer.getId().value()).orElse(null);
        if (entity == null) {
            entity = CustomerPersistenceMapper.toEntity(customer);
        } else {
            entity.setCpfHash(customer.getCpfHash());
            entity.setCpfHashScheme(customer.getCpfHashScheme());
            entity.setCpfLast4(customer.getCpfLast4());
            entity.setFullName(customer.getFullName());
            entity.setEmail(customer.getEmail());
            entity.setStatus(customer.getStatus().name());
            entity.setCreatedAt(customer.getCreatedAt());
            entity.setUpdatedAt(customer.getUpdatedAt());
        }
        CustomerJpaEntity saved = repository.saveAndFlush(entity);
        entityManager.refresh(saved);
        return CustomerPersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<Customer> findById(CustomerId id) {
        return repository.findById(id.value())
                .map(CustomerPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByCpfHash(String cpfHash) {
        return repository.existsByCpfHash(cpfHash);
    }

    @Override
    public boolean existsByCpfHashAndCpfHashScheme(String cpfHash, CpfHashScheme cpfHashScheme) {
        return repository.existsByCpfHashAndCpfHashScheme(cpfHash, cpfHashScheme);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmail(email);
    }
}
