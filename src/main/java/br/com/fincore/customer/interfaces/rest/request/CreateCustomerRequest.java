package br.com.fincore.customer.interfaces.rest.request;

import br.com.fincore.customer.application.dto.CreateCustomerCommand;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record CreateCustomerRequest(
        @NotBlank(message = "CPF is required!")
        @Size(max = 14, message = "CPF must not exceed 14 characters")
        String cpf,

        @NotBlank(message = "Full name is required!")
        @Size(max = 160, message = "Full name must not exceed 160 characters")
        String fullName,

        @NotBlank(message = "Email is required!")
        @Email(message = "Invalid email format")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email) {

    public CreateCustomerRequest {
        cpf = cpf == null ? null : cpf.trim();
        fullName = fullName == null ? null : fullName.trim();
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public CreateCustomerCommand toCommand(){
        return new CreateCustomerCommand(cpf, fullName, email);
    }
}

