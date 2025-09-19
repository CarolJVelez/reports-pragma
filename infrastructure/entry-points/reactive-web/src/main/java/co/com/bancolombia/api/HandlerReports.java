package co.com.bancolombia.api;

import co.com.bancolombia.api.dto.response.ReportsResponse;
import co.com.bancolombia.model.reports.Reports;
import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.usecase.reports.ReportsCase;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.format.DateTimeFormatter;

@Component
@RequiredArgsConstructor
public class HandlerReports {

    private final ReportsCase reportsCase;
    private final LoggerRepository logger;

    public Mono<ReportsResponse> getSnapshot() {
        return reportsCase.getReports()
                .map(this::toResponse)
                .doOnSubscribe(s -> logger.info("[HTTP] Getting reports snapshot"))
                .doOnSuccess(r -> logger.info("[HTTP] Snapshot OK -> total={}, amount={}",
                        r.getTotalApprovedLoans(), r.getTotalApprovedAmount()))
                .doOnError(e -> logger.error("[HTTP] Snapshot ERROR", e));
    }

    private ReportsResponse toResponse(Reports r) {
        return ReportsResponse.builder()
                .approvedId(r.getApprovedId())
                .totalApprovedLoans(r.getTotal())
                .totalApprovedAmount(r.getTotalAmount())
                .updatedDate(r.getUpdatedDate() == null
                        ? ""
                        : r.getUpdatedDate().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
                .build();
    }


}