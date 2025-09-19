package co.com.bancolombia.usecase;

import co.com.bancolombia.model.reports.LoanApprovalEvent;
import co.com.bancolombia.model.reports.Reports;
import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.model.reports.gateways.ReportsRepository;
import co.com.bancolombia.usecase.reports.ReportsCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportsCaseTest {

    @Mock private ReportsRepository reportsRepository;
    @Mock private LoggerRepository logger;

    @InjectMocks
    private ReportsCase useCase;

    private Reports sample;

    @BeforeEach
    void setUp() {
        sample = Reports.builder()
                .approvedId("SNAPSHOT")
                .total(5L)
                .totalAmount(new BigDecimal("12345.67"))
                .updatedDate(OffsetDateTime.now())
                .build();
    }

    @Test
    void getReports_whenPresent_shouldReturn() {
        when(reportsRepository.getReports()).thenReturn(Mono.just(sample));

        StepVerifier.create(useCase.getReports())
                .expectNextMatches(r -> r.getTotal() == 5 && r.getTotalAmount().compareTo(new BigDecimal("12345.67")) == 0)
                .verifyComplete();
    }

    /*@Test
    void getReports_whenEmpty_shouldEmitNotFound() {
        when(reportsRepository.getReports()).thenReturn(Mono.empty());

        StepVerifier.create(useCase.getReports())
                .expectErrorMatches(e -> e.getClass().getSimpleName().equals("NotFoundException"))
                .verify();
    }*/

    @Test
    void getReports_whenRepositoryErrors_shouldMapToRuntime() {
        when(reportsRepository.getReports()).thenReturn(Mono.error(new RuntimeException("boom")));

        StepVerifier.create(useCase.getReports())
                .expectError(RuntimeException.class)
                .verify();
    }

    @Test
    void processApprovalEvent_whenNull_shouldError() {
        StepVerifier.create(useCase.processApprovalEvent(null))
                .expectError(IllegalArgumentException.class)
                .verify();
    }

    @Test
    void processApprovalEvent_whenMissingRequestId_shouldError() {
        LoanApprovalEvent e = LoanApprovalEvent.builder()
                .status("APROBADO")
                .amount(new BigDecimal("1000"))
                .updatedAt(OffsetDateTime.now())
                .build();

        StepVerifier.create(useCase.processApprovalEvent(e))
                .expectError(IllegalArgumentException.class)
                .verify();
    }

    @Test
    void processApprovalEvent_whenNullAmount_shouldError() {
        LoanApprovalEvent e = LoanApprovalEvent.builder()
                .requestId("REQ-1")
                .status("APROBADO")
                .amount(null)
                .build();

        StepVerifier.create(useCase.processApprovalEvent(e))
                .expectError(IllegalArgumentException.class)
                .verify();
    }

    @Test
    void processApprovalEvent_whenNegativeAmount_shouldError() {
        LoanApprovalEvent e = LoanApprovalEvent.builder()
                .requestId("REQ-1")
                .status("APROBADO")
                .amount(new BigDecimal("-1"))
                .build();

        StepVerifier.create(useCase.processApprovalEvent(e))
                .expectError(IllegalArgumentException.class)
                .verify();
    }

    @Test
    void processApprovalEvent_whenNotApproved_shouldBeNoOp() {
        LoanApprovalEvent e = LoanApprovalEvent.builder()
                .requestId("REQ-1")
                .status("PENDIENTE")
                .amount(new BigDecimal("500"))
                .build();

        StepVerifier.create(useCase.processApprovalEvent(e))
                .verifyComplete();

        verify(reportsRepository, never()).applyApprovedEvent(anyString(), any());
    }

    @Test
    void processApprovalEvent_whenApproved_shouldApply() {
        LoanApprovalEvent e = LoanApprovalEvent.builder()
                .requestId("REQ-99")
                .status("aprobado")
                .amount(new BigDecimal("2500"))
                .build();

        when(reportsRepository.applyApprovedEvent("REQ-99", new BigDecimal("2500")))
                .thenReturn(Mono.empty());

        StepVerifier.create(useCase.processApprovalEvent(e))
                .verifyComplete();

        verify(reportsRepository, times(1)).applyApprovedEvent("REQ-99", new BigDecimal("2500"));
    }
}