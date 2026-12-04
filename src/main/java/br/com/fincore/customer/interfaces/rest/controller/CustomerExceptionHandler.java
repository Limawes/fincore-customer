package br.com.fincore.customer.interfaces.rest.controller;

import br.com.fincore.customer.domain.exception.CustomerNotFoundException;
import br.com.fincore.customer.domain.exception.DuplicateCustomerException;
import br.com.fincore.customer.domain.exception.InvalidCpfException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CustomerExceptionHandler {

    @ExceptionHandler(DuplicateCustomerException.class)
    ProblemDetail handleDuplicateCustomer() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "A customer with the supplied CPF or email already exists."
        );
    }

    @ExceptionHandler(InvalidCpfException.class)
    ProblemDetail handleInvalidCpf() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "CPF is invalid.");
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    ProblemDetail handleCustomerNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Customer was not found.");
    }
}
