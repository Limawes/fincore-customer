package br.com.fincore.customer.application.usecase;

import br.com.fincore.customer.domain.port.CustomerRepositoryPort;
import br.com.fincore.customer.application.dto.CreateCustomerCommand;
import br.com.fincore.customer.application.dto.CustomerResult;
import br.com.fincore.customer.domain.exception.DuplicateCustomerException;
import br.com.fincore.customer.domain.model.Cpf;
import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;

import java.nio.charset.StandardCharsets;

public class CreateCustomerUseCase {

    private final CustomerRepositoryPort repositoryPort;
    private final String cpfPepper;

    public CreateCustomerUseCase(CustomerRepositoryPort repositoryPort, String cpfPepper) {
        if (cpfPepper == null || cpfPepper.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("CUSTOMER_CPF_PEPPER must contain at least 32 bytes");
        }
        this.repositoryPort = repositoryPort;
        this.cpfPepper = cpfPepper;
    }

    public CustomerResult execute(CreateCustomerCommand command) {
        Cpf cpf = new Cpf(command.rawCpf());
        String cpfHash = cpf.getHash(cpfPepper);
        String cpfLast4 = cpf.getLast4Digits();

        if (repositoryPort.existsByCpfHash(cpfHash)) {
            throw new DuplicateCustomerException("Customer with given CPF already exists");
        }
        if (repositoryPort.existsByEmail(command.email())) {
            throw new DuplicateCustomerException("Customer with given Email already exists");
        }

        Customer customer = Customer.create(
                CustomerId.newId(),
                cpfHash,
                cpfLast4,
                command.fullName(),
                command.email()
        );
        Customer newCustomer = repositoryPort.save(customer);
        return CustomerResult.fromDomain(newCustomer);
    }

}
