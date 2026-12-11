package com.academia.enrollment.features.enrollments.liststudentcourses;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint (REPR): traduce HTTP a la Query, invoca el caso de uso y arma el Response.
 */
@RestController
public class ListStudentCoursesEndpoint {

    private final ListStudentCoursesHandler handler;

    public ListStudentCoursesEndpoint(ListStudentCoursesHandler handler) {
        this.handler = handler;
    }

    @GetMapping(path = "/api/students/{id}/courses", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ListStudentCoursesResponse> handle(@PathVariable("id") Long studentId) {
        return handler.handle(new ListStudentCoursesQuery(studentId)).stream()
                .map(ListStudentCoursesResponse::from)
                .toList();
    }
}
