package br.com.fincore.customer.configuration;

import br.com.fincore.customer.application.usecase.CreateCustomerUseCase;
import br.com.fincore.customer.application.usecase.FindCustomerUseCase;
import br.com.fincore.customer.application.usecase.BlockCustomerUseCase;
import br.com.fincore.customer.application.usecase.UpdateCustomerUseCase;
import br.com.fincore.customer.domain.port.CustomerRepositoryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    public CreateCustomerUseCase createCustomerUseCase(
            CustomerRepositoryPort repositoryPort,
            @Value("${customer.cpf.pepper}") String cpfPepper) {
        return new CreateCustomerUseCase(repositoryPort, cpfPepper);
    }

    @Bean
    public FindCustomerUseCase findCustomerUseCase(CustomerRepositoryPort repositoryPort) {
        return new FindCustomerUseCase(repositoryPort);
    }

    @Bean
    public UpdateCustomerUseCase updateCustomerUseCase(CustomerRepositoryPort repositoryPort) {
        return new UpdateCustomerUseCase(repositoryPort);
    }

    @Bean
    public BlockCustomerUseCase blockCustomerUseCase(CustomerRepositoryPort repositoryPort) {
        return new BlockCustomerUseCase(repositoryPort);
    }
}
