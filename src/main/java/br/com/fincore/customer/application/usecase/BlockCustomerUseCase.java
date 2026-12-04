package br.com.fincore.customer.application.usecase;

import br.com.fincore.customer.application.dto.CustomerResult;
import br.com.fincore.customer.domain.exception.CustomerNotFoundException;
import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.domain.port.CustomerRepositoryPort;

public class BlockCustomerUseCase {

    private final CustomerRepositoryPort repositoryPort;

    public BlockCustomerUseCase(CustomerRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    public CustomerResult execute(CustomerId customerId) {
        Customer customer = repositoryPort.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException("Customer was not found"));
        customer.block();
        return CustomerResult.fromDomain(repositoryPort.save(customer));
    }
}
