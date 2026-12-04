package br.com.fincore.customer.infrastructure.persistance.adapter;

import br.com.fincore.customer.domain.port.CustomerRepositoryPort;
import br.com.fincore.customer.domain.model.CpfHashScheme;
import br.com.fincore.customer.domain.exception.DuplicateCustomerException;
import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.infrastructure.persistance.entity.CustomerJpaEntity;
import br.com.fincore.customer.infrastructure.persistance.mapper.CustomerPersistenceMapper;
import br.com.fincore.customer.infrastructure.persistance.repository.SpringDataCustomerRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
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
        try {
            CustomerJpaEntity entity = repository.findById(customer.getId().value())
                    .map(existing -> CustomerPersistenceMapper.updateEntity(customer, existing))
                    .orElseGet(() -> CustomerPersistenceMapper.toEntity(customer));
            CustomerJpaEntity saved = repository.saveAndFlush(entity);
            entityManager.refresh(saved);
            return CustomerPersistenceMapper.toDomain(saved);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getMostSpecificCause() instanceof SQLException sqlException
                    && "23505".equals(sqlException.getSQLState())) {
                throw new DuplicateCustomerException(
                        "Customer with given CPF or email already exists"
                );
            }
            throw exception;
        }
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

    @Override
    public boolean existsByEmailAndIdNot(String email, CustomerId customerId) {
        return repository.existsByEmailAndIdNot(email, customerId.value());
    }
}
