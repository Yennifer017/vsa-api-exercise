package com.academia.enrollment.features.courses.listcoursestudents;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint (REPR): traduce HTTP a la Query, invoca el caso de uso y arma el Response.
 * {@code from} y {@code to} son obligatorios y en formato ISO {@code yyyy-MM-dd}; si faltan o tienen
 * otro formato se responde 400 {@code MALFORMED_REQUEST}.
 */
@RestController
public class ListCourseStudentsEndpoint {

    private final ListCourseStudentsHandler handler;

    public ListCourseStudentsEndpoint(ListCourseStudentsHandler handler) {
        this.handler = handler;
    }

    @GetMapping(path = "/api/courses/{code}/students", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ListCourseStudentsResponse> handle(
            @PathVariable("code") String code,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return handler.handle(new ListCourseStudentsQuery(code, from, to)).stream()
                .map(ListCourseStudentsResponse::from)
                .toList();
    }
}
