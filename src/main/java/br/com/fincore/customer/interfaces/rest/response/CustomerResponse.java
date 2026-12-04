package br.com.fincore.customer.interfaces.rest.response;

import br.com.fincore.customer.application.dto.CustomerResult;

import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String cpfLast4,
        String fullName,
        String email,
        String status,
        Instant createdAt,
        Instant updatedAt) {

    public static CustomerResponse fromResult(CustomerResult result){
        return new CustomerResponse(
                result.id(),
                result.cpfLast4(),
                result.fullName(),
                result.email(),
                result.status().name(),
                result.createdAt(),
                result.updatedAt()
        );
    }
}
