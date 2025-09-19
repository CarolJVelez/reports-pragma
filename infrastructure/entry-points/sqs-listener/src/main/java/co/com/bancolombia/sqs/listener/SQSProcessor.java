package co.com.bancolombia.sqs.listener;

import co.com.bancolombia.model.reports.LoanApprovalEvent;
import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.sqs.listener.dto.MessageSQS;
import co.com.bancolombia.usecase.reports.ReportsCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.services.sqs.model.Message;

import java.util.Locale;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class SQSProcessor implements Function<Message, Mono<Void>> {

    private final ReportsCase reportsCase;
    private final ObjectMapper mapper;
    private final LoggerRepository logger;

    @Value("${entrypoint.sqs.queueUrl}")
    private String queueUrl;

    @Value("${entrypoint.sqs.region}")
    private String region;

    @PostConstruct
    void boot() {
        logger.info("[BOOT] SQS url={} region={}", queueUrl, region);
    }

    @Override
    public Mono<Void> apply(Message message) {
        logger.info("[SQS RECV] messageId={} body={}", message.messageId(), message.body());

        return Mono.fromCallable(() -> mapper.readValue(message.body(), MessageSQS.class))
                .flatMap(payload -> {
                    logger.info("[SQS PARSED] loanId={} status={} email={} obs={}",
                            payload.getLoanId(), payload.getStatus(), payload.getEmail(), payload.getObservations());

                    String s = payload.getStatus() == null ? "" : payload.getStatus().trim().toUpperCase(Locale.ROOT);
                    boolean approved = "APPROVED".equals(s) || "APROBADO".equals(s) || "APROBADA".equals(s);
                    if (!approved) {
                        logger.info("[SQS SKIP] Not approved. loanId={} status={}", payload.getLoanId(), payload.getStatus());
                        return Mono.empty();
                    }

                    LoanApprovalEvent event = LoanApprovalEvent.builder()
                            .requestId(String.valueOf(payload.getLoanId()))
                            .status(s)
                            .amount(payload.getAmount())
                            .updatedAt(payload.getUpdatedAt())
                            .build();

                    return reportsCase.processApprovalEvent(event)
                            .doOnSuccess(v -> logger.info("[UPDATE OK] loanId={} amount={}", payload.getLoanId(), payload.getAmount()))
                            .doOnError(err -> logger.error("[UPDATE ERROR] loanId={} error={}", payload.getLoanId(), err.getMessage(), err))
                            .then();
                })
                .onErrorResume(err -> {
                    logger.error("[SQS PROCESS ERROR] messageId={} error={}", message.messageId(), err.getMessage(), err);
                    return Mono.empty();
                });
    }
}
