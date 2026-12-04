package br.com.fincore.customer.interfaces.rest.controller;

import br.com.fincore.customer.application.usecase.CreateCustomerUseCase;
import br.com.fincore.customer.application.dto.CustomerResult;
import br.com.fincore.customer.application.usecase.BlockCustomerUseCase;
import br.com.fincore.customer.application.usecase.FindCustomerUseCase;
import br.com.fincore.customer.application.usecase.UpdateCustomerUseCase;
import br.com.fincore.customer.domain.model.CustomerId;
import br.com.fincore.customer.interfaces.rest.request.CreateCustomerRequest;
import br.com.fincore.customer.interfaces.rest.request.UpdateCustomerRequest;
import br.com.fincore.customer.interfaces.rest.response.CustomerResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {

    private final CreateCustomerUseCase createCustomerUseCase;
    private final FindCustomerUseCase findCustomerUseCase;
    private final UpdateCustomerUseCase updateCustomerUseCase;
    private final BlockCustomerUseCase blockCustomerUseCase;

    public CustomerController(
            CreateCustomerUseCase createCustomerUseCase,
            FindCustomerUseCase findCustomerUseCase,
            UpdateCustomerUseCase updateCustomerUseCase,
            BlockCustomerUseCase blockCustomerUseCase) {
        this.createCustomerUseCase = createCustomerUseCase;
        this.findCustomerUseCase = findCustomerUseCase;
        this.updateCustomerUseCase = updateCustomerUseCase;
        this.blockCustomerUseCase = blockCustomerUseCase;
    }

    @PostMapping("/v1.0/create")
    public ResponseEntity<CustomerResponse> create(Principal principal,
                                                   @Valid @RequestBody CreateCustomerRequest request) {
        CustomerResult result = createCustomerUseCase.execute(request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED).body(CustomerResponse.fromResult(result));
    }

    @GetMapping("/v1.0/{id}")
    public ResponseEntity<CustomerResponse> getCustomer(Principal principal,
                                                   @Valid @PathVariable UUID id) {
        CustomerResult result = findCustomerUseCase.findById(new CustomerId(id));
        return ResponseEntity.status(HttpStatus.OK).body(CustomerResponse.fromResult(result));
    }

    @PutMapping("/v1.0/{id}")
    public ResponseEntity<CustomerResponse> update(
            @Valid @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request) {
        CustomerResult result = updateCustomerUseCase.execute(
                new CustomerId(id),
                request.toCommand()
        );
        return ResponseEntity.ok(CustomerResponse.fromResult(result));
    }

    @PatchMapping("/v1.0/{id}/block")
    public ResponseEntity<CustomerResponse> block(@Valid @PathVariable UUID id) {
        CustomerResult result = blockCustomerUseCase.execute(new CustomerId(id));
        return ResponseEntity.ok(CustomerResponse.fromResult(result));
    }
}
