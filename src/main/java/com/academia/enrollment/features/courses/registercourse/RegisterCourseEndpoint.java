package com.academia.enrollment.features.courses.registercourse;

import com.academia.enrollment.shared.domain.Course;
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
public class RegisterCourseEndpoint {

    private final RegisterCourseHandler handler;

    public RegisterCourseEndpoint(RegisterCourseHandler handler) {
        this.handler = handler;
    }

    @PostMapping(
            path = "/api/courses",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterCourseResponse handle(@Valid @RequestBody RegisterCourseRequest request) {
        Course course = handler.handle(request.toCommand());
        return RegisterCourseResponse.from(course);
    }
}
