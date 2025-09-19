package co.com.bancolombia.model.reports.gateways;


import co.com.bancolombia.model.reports.Reports;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface ReportsRepository {

    Mono<Reports> getReports();
    Mono<Void> applyApprovedEvent(String requestId, BigDecimal amount);

}
