package co.com.bancolombia.dynamodb;

import co.com.bancolombia.dynamodb.helper.TemplateAdapterOperations;
import co.com.bancolombia.model.reports.Reports;
import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.model.reports.gateways.ReportsRepository;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedAsyncClient;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.GetItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbAsyncClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;


@Repository
public class DynamoDBTemplateAdapter
        extends TemplateAdapterOperations<Reports, String, ReportsEntity>
        implements ReportsRepository {

    private static final String PK_VALUE = "APROBADO";

    private final DynamoDbEnhancedAsyncClient enhanced;
    private final DynamoDbAsyncClient dynamo;
    private final LoggerRepository logger;
    private final String tableName;

    public DynamoDBTemplateAdapter(
            DynamoDbEnhancedAsyncClient enhanced,
            DynamoDbAsyncClient dynamo,
            ObjectMapper mapper,
            LoggerRepository logger,
            @Value("${app.dynamo.countersTable:approved_loans}") String tableName
    ) {
        super(enhanced, mapper, entity -> mapper.map(entity, Reports.class), tableName /* sin índices */);
        this.enhanced = enhanced;
        this.dynamo = dynamo;
        this.logger = logger;
        this.tableName = tableName;
    }

    @Override
    public Mono<Reports> getReports() {
        var table = enhanced.table(tableName, TableSchema.fromBean(ReportsEntity.class));
        var req = GetItemEnhancedRequest.builder()
                .key(Key.builder().partitionValue(PK_VALUE).build())
                .build();

        return Mono.fromFuture(table.getItem(req))
                .map(entity -> {
                    if (entity == null) {
                        return Reports.builder()
                                .approvedId(PK_VALUE)
                                .total(0L)
                                .totalAmount(BigDecimal.ZERO)
                                .updatedDate(null)
                                .build();
                    }
                    return Reports.builder()
                            .approvedId(entity.getApprovedId())
                            .total(entity.getTotalApprovedLoans())
                            .totalAmount(entity.getTotalApprovedAmount() == null
                                    ? BigDecimal.ZERO
                                    : entity.getTotalApprovedAmount())
                            .updatedDate(entity.getUpdatedDate())
                            .build();
                })
                .switchIfEmpty(Mono.just(
                        Reports.builder()
                                .approvedId(PK_VALUE)
                                .total(0L)
                                .totalAmount(BigDecimal.ZERO)
                                .updatedDate(null)
                                .build()
                ))
                .doOnError(e -> logger.error("[DDB getReports] error", e));
    }

    @Override
    public Mono<Void> applyApprovedEvent(String requestId, BigDecimal amount) {
        final String now = OffsetDateTime.now().toString();
        var key = Map.of("approvedId", AttributeValue.builder().s(PK_VALUE).build());

        var update = UpdateItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .updateExpression("ADD #t :one, #a :inc SET #u = :now")
                .expressionAttributeNames(Map.of(
                        "#t", "totalApprovedLoans",
                        "#a", "totalApprovedAmount",
                        "#u", "updatedDate"
                ))
                .expressionAttributeValues(Map.of(
                        ":one", AttributeValue.builder().n("1").build(),
                        ":inc", AttributeValue.builder().n(amount.toPlainString()).build(),
                        ":now", AttributeValue.builder().s(now).build()
                ))
                .build();

        return Mono.fromFuture(dynamo.updateItem(update))
                .doOnSuccess(ok -> logger.info("[DDB applyApprovedEvent] +1 / +{} OK (requestId={})", amount, requestId))
                .doOnError(e -> logger.error("[DDB applyApprovedEvent] error (requestId=" + requestId + ")", e))
                .then();
    }
}