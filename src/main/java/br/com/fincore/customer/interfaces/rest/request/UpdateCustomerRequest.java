package br.com.fincore.customer.interfaces.rest.request;

import br.com.fincore.customer.application.dto.UpdateCustomerCommand;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record UpdateCustomerRequest(
        @NotBlank(message = "Full name is required!")
        @Size(max = 160, message = "Full name must not exceed 160 characters")
        String fullName,

        @NotBlank(message = "Email is required!")
        @Email(message = "Invalid email format")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email) {

    public UpdateCustomerRequest {
        fullName = fullName == null ? null : fullName.trim();
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public UpdateCustomerCommand toCommand() {
        return new UpdateCustomerCommand(fullName, email);
    }
}
