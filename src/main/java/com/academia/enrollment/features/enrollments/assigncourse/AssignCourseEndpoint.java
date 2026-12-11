package com.academia.enrollment.features.enrollments.assigncourse;

import com.academia.enrollment.shared.domain.Enrollment;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint (REPR): único punto del slice que conoce HTTP.
 * Request -> Command -> caso de uso -> Response.
 */
@RestController
public class AssignCourseEndpoint {

    private final AssignCourseHandler handler;

    public AssignCourseEndpoint(AssignCourseHandler handler) {
        this.handler = handler;
    }

    @PostMapping(
            path = "/api/students/{id}/courses",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AssignCourseResponse handle(
            @PathVariable("id") Long studentId,
            @Valid @RequestBody AssignCourseRequest request) {
        AssignCourseCommand command = new AssignCourseCommand(studentId, request.cursoId());
        Enrollment enrollment = handler.handle(command);
        return AssignCourseResponse.from(enrollment);
    }
}
