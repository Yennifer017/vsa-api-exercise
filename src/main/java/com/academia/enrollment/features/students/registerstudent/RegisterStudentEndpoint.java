package com.academia.enrollment.features.students.registerstudent;

import com.academia.enrollment.shared.domain.Student;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint (REPR): traduce HTTP al Command, invoca el caso de uso y arma el Response.
 */
@RestController
public class RegisterStudentEndpoint {

    private final RegisterStudentHandler handler;

    public RegisterStudentEndpoint(RegisterStudentHandler handler) {
        this.handler = handler;
    }

    @PostMapping(
            path = "/api/students",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterStudentResponse handle(@Valid @RequestBody RegisterStudentRequest request) {
        Student student = handler.handle(request.toCommand());
        return RegisterStudentResponse.from(student);
    }
}
