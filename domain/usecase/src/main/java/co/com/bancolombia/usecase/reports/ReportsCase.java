package co.com.bancolombia.usecase.reports;

import co.com.bancolombia.model.exceptions.NotFoundException;
import co.com.bancolombia.model.reports.LoanApprovalEvent;
import co.com.bancolombia.model.reports.Reports;
import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.model.reports.gateways.ReportsRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Locale;

@RequiredArgsConstructor
public class ReportsCase {

    private static final String STATUS_APPROVED_ES = "APROBADO";

    private final ReportsRepository reportsRepository;
    private final LoggerRepository logger;

    /**
     * Consulta el snapshot actual (para el endpoint).
     */
    public Mono<Reports> getReports() {
        return reportsRepository.getReports()
                .switchIfEmpty(Mono.error(new NotFoundException("No hay datos de reportes")))
                .onErrorMap(e -> {
                    logger.error("Error consultando DynamoDB: {}", e.getMessage(), e);
                    return new RuntimeException("Error consultando DynamoDB", e);
                });
    }

    /**
     * Procesa un evento de aprobación de préstamo.
     * - Valida requestId y amount
     * - Ignora si el status no es aprobado
     * - Si es aprobado, delega a ReportsRepository.applyApprovedEvent()
     */
    public Mono<Void> processApprovalEvent(LoanApprovalEvent event) {
        return Mono.justOrEmpty(event)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Event must not be null")))
                .flatMap(this::validateEvent)
                .flatMap(validEvent -> {
                    if (!isApproved(validEvent.getStatus())) {
                        logger.info("Event not approved, skipping. requestId={}", validEvent.getRequestId());
                        return Mono.empty();
                    }
                    BigDecimal amount = validEvent.getAmount();
                    String requestId = validEvent.getRequestId();
                    logger.info("Processing approved event. requestId={}, amount={}", requestId, amount);

                    return reportsRepository.applyApprovedEvent(requestId, amount)
                            .doOnSuccess(v -> logger.info("Approved event applied. requestId={}", requestId))
                            .doOnError(e -> logger.error("Error applying approved event. requestId=" + requestId, e));
                });
    }

    // ---- helpers ----

    private boolean isApproved(String statusRaw) {
        if (statusRaw == null) return false;
        String s = statusRaw.trim().toUpperCase(Locale.ROOT);
        return STATUS_APPROVED_ES.equals(s);
    }

    private Mono<LoanApprovalEvent> validateEvent(LoanApprovalEvent e) {
        if (e.getRequestId() == null || e.getRequestId().isBlank()) {
            return Mono.error(new IllegalArgumentException("requestId is required"));
        }
        if (e.getAmount() == null) {
            return Mono.error(new IllegalArgumentException("amount is required"));
        }
        if (e.getAmount().signum() < 0) {
            return Mono.error(new IllegalArgumentException("amount must be >= 0"));
        }
        return Mono.just(e);
    }
}
