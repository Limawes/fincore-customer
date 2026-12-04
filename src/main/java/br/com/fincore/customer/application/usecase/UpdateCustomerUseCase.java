package br.com.fincore.customer.application.usecase;

import br.com.fincore.customer.application.dto.CustomerResult;
import br.com.fincore.customer.application.dto.UpdateCustomerCommand;
import br.com.fincore.customer.domain.exception.CustomerNotFoundException;
import br.com.fincore.customer.domain.exception.DuplicateCustomerException;
import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.domain.port.CustomerRepositoryPort;

public class UpdateCustomerUseCase {

    private final CustomerRepositoryPort repositoryPort;

    public UpdateCustomerUseCase(CustomerRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    public CustomerResult execute(CustomerId customerId, UpdateCustomerCommand command) {
        Customer customer = repositoryPort.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException("Customer was not found"));

        if (repositoryPort.existsByEmailAndIdNot(command.email(), customerId)) {
            throw new DuplicateCustomerException("Customer with given email already exists");
        }

        customer.updateProfile(command.fullName(), command.email());
        return CustomerResult.fromDomain(repositoryPort.save(customer));
    }
}
