package br.com.fincore.customer.infrastructure.persistance.mapper;

import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.domain.model.CustomerStatus;
import br.com.fincore.customer.infrastructure.persistance.entity.CustomerJpaEntity;

public class CustomerPersistenceMapper {

    public static CustomerJpaEntity toEntity(Customer customer) {
        return new CustomerJpaEntity(
                customer.getId().value(),
                customer.getCpfHash(),
                customer.getCpfHashScheme(),
                customer.getCpfLast4(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getStatus().name(),
                customer.getCreatedAt(),
                customer.getUpdatedAt(),
                null
        );
    }

    public static CustomerJpaEntity updateEntity(Customer customer, CustomerJpaEntity entity) {
        entity.setCpfHash(customer.getCpfHash());
        entity.setCpfHashScheme(customer.getCpfHashScheme());
        entity.setCpfLast4(customer.getCpfLast4());
        entity.setFullName(customer.getFullName());
        entity.setEmail(customer.getEmail());
        entity.setStatus(customer.getStatus().name());
        entity.setCreatedAt(customer.getCreatedAt());
        entity.setUpdatedAt(customer.getUpdatedAt());
        return entity;
    }


    public static Customer toDomain(CustomerJpaEntity entity) {
        return new Customer(
                new CustomerId(entity.getId()),
                entity.getCpfHash(),
                entity.getCpfHashScheme(),
                entity.getCpfLast4(),
                entity.getFullName(),
                entity.getEmail(),
                CustomerStatus.valueOf(entity.getStatus()),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
