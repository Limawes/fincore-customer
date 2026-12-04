package br.com.fincore.customer.interfaces.rest.request;

import br.com.fincore.customer.domain.model.CustomerStatus;
import jakarta.validation.constraints.NotNull;

public record CustomerStatusRequest(@NotNull CustomerStatus status) {
}
