package co.com.bancolombia.api.controller;

import co.com.bancolombia.api.HandlerReports;
import co.com.bancolombia.api.dto.response.ReportsResponse;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/reportes")
@RequiredArgsConstructor
@OpenAPIDefinition(info = @Info(
        title = "Documentación de reportes de prestamos",
        version = "v1",
        description = "Endpoints para verificar saldos de prestamos"))
public class ReportsController {

    private final HandlerReports handler;

    @Operation(summary = "Detalles del dinero prestado por la compañia", tags = {"Reportes"})
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ASESOR')")
    public Mono<ResponseEntity<ReportsResponse>> getReports() {
        return handler.getSnapshot()
                .map(ResponseEntity::ok);
    }
}