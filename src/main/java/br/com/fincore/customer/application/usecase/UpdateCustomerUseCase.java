package br.com.fincore.customer.application.usecase;

import br.com.fincore.customer.application.dto.CustomerResult;
import br.com.fincore.customer.application.dto.UpdateCustomerCommand;
import br.com.fincore.customer.domain.exception.CustomerNotFoundException;
import br.com.fincore.customer.domain.exception.DuplicateCustomerException;
import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.domain.model.CustomerStatus;
import br.com.fincore.customer.domain.port.CustomerRepositoryPort;

import java.util.Locale;

public class UpdateCustomerUseCase {

    private final CustomerRepositoryPort repositoryPort;

    public UpdateCustomerUseCase(CustomerRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    public CustomerResult execute(CustomerId id, UpdateCustomerCommand command) {
        return updateProfile(id, command);
    }

    public CustomerResult updateProfile(CustomerId id, UpdateCustomerCommand command) {
        Customer customer = findCustomer(id);
        String email = normalizeEmail(command.email());
        if (repositoryPort.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateCustomerException("Customer with given Email already exists");
        }

        customer.updateProfile(command.fullName().trim(), email);
        return CustomerResult.fromDomain(repositoryPort.save(customer));
    }

    public CustomerResult changeStatus(CustomerId id, CustomerStatus status) {
        Customer customer = findCustomer(id);
        customer.changeStatus(status);
        return CustomerResult.fromDomain(repositoryPort.save(customer));
    }

    private Customer findCustomer(CustomerId id) {
        return repositoryPort.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException("Customer was not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
