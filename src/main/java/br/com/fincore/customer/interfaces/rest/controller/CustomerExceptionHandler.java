package br.com.fincore.customer.interfaces.rest.controller;

import br.com.fincore.customer.domain.exception.CustomerNotFoundException;
import br.com.fincore.customer.domain.exception.DuplicateCustomerException;
import br.com.fincore.customer.domain.exception.InvalidCpfException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CustomerExceptionHandler {

    @ExceptionHandler(InvalidCpfException.class)
    ProblemDetail handleInvalidCpf() {
        return problem(HttpStatus.BAD_REQUEST, "CPF is invalid");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidationFailure() {
        return problem(HttpStatus.BAD_REQUEST, "Request validation failed");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadableRequest() {
        return problem(HttpStatus.BAD_REQUEST, "Request body is invalid");
    }

    @ExceptionHandler(DuplicateCustomerException.class)
    ProblemDetail handleDuplicateCustomer() {
        return problem(HttpStatus.CONFLICT, "A Customer with this CPF or email already exists");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataConflict() {
        return problem(HttpStatus.CONFLICT, "Customer data conflicts with an existing profile");
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    ProblemDetail handleCustomerNotFound() {
        return problem(HttpStatus.NOT_FOUND, "Customer was not found");
    }

    private ProblemDetail problem(HttpStatus status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
