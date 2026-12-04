package br.com.fincore.customer.application.usecase;

import br.com.fincore.customer.domain.port.CustomerRepositoryPort;
import br.com.fincore.customer.application.dto.CreateCustomerCommand;
import br.com.fincore.customer.application.dto.CustomerResult;
import br.com.fincore.customer.domain.exception.DuplicateCustomerException;
import br.com.fincore.customer.domain.model.Cpf;
import br.com.fincore.customer.domain.model.CpfHashScheme;
import br.com.fincore.customer.domain.model.Customer;
import br.com.fincore.customer.domain.model.CustomerId;

import java.util.Locale;

public class CreateCustomerUseCase {

    private final CustomerRepositoryPort repositoryPort;
    private final String cpfPepper;

    public CreateCustomerUseCase(CustomerRepositoryPort repositoryPort, String cpfPepper) {
        this.repositoryPort = repositoryPort;
        if (cpfPepper == null || cpfPepper.isBlank()) {
            throw new IllegalArgumentException("customer.cpf.pepper must be configured");
        }
        this.cpfPepper = cpfPepper;
    }

    public CustomerResult execute(CreateCustomerCommand command) {
        Cpf cpf = new Cpf(command.rawCpf());
        String cpfHash = cpf.getHash(cpfPepper);
        String cpfLast4 = cpf.getLast4Digits();
        String email = normalizeEmail(command.email());
        String fullName = command.fullName().trim();

        if (repositoryPort.existsByCpfHash(cpfHash)
                || repositoryPort.existsByCpfHashAndCpfHashScheme(
                cpf.getLegacyHash(), CpfHashScheme.LEGACY_SHA256)) {
            throw new DuplicateCustomerException("Customer with given CPF already exists");
        }
        if (repositoryPort.existsByEmail(email)) {
            throw new DuplicateCustomerException("Customer with given Email already exists");
        }

        Customer customer = Customer.create(
                CustomerId.newId(),
                cpfHash,
                cpfLast4,
                fullName,
                email
        );
        Customer newCustomer = repositoryPort.save(customer);
        return CustomerResult.fromDomain(newCustomer);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
