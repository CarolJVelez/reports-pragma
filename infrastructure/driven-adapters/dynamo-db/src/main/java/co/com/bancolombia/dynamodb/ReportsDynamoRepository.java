package co.com.bancolombia.dynamodb;

import co.com.bancolombia.model.reports.Reports;
import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.model.reports.gateways.ReportsRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.services.dynamodb.DynamoDbAsyncClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.OffsetDateTime;
import java.util.Map;

@RequiredArgsConstructor
public class ReportsDynamoRepository implements ReportsRepository {

    private final DynamoDbAsyncClient dynamo;
    private final LoggerRepository logger;
    private final String tableName; // approved_loans

    private static final String PK_VALUE = "APROBADO";

    @Override
    public Mono<Reports> getReports() {
        var key = Map.of("approvedId", AttributeValue.builder().s(PK_VALUE).build());
        var req = GetItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .consistentRead(true)
                .build();

        return Mono.fromFuture(dynamo.getItem(req))
                .map(resp -> {
                    var item = resp.item();
                    if (item == null || item.isEmpty()) {
                        return Reports.builder()
                                .approvedId(PK_VALUE)
                                .total(0L)
                                .totalAmount(BigDecimal.ZERO)
                                .updatedDate(null)
                                .build();
                    }
                    long total = item.containsKey("totalApprovedLoans")
                            ? Long.parseLong(item.get("totalApprovedLoans").n()) : 0L;

                    BigInteger totalAmount = item.containsKey("totalApprovedAmount")
                            ? new BigDecimal(item.get("totalApprovedAmount").n()).toBigInteger()
                            : BigInteger.ZERO;

                    String updatedStr = item.getOrDefault("updatedDate",
                            AttributeValue.builder().s("").build()).s();

                    return Reports.builder()
                            .approvedId(PK_VALUE)
                            .total(total)
                            .totalAmount(new BigDecimal(totalAmount))
                            .updatedDate((updatedStr == null || updatedStr.isBlank())
                                    ? null : OffsetDateTime.parse(updatedStr))
                            .build();
                })
                .doOnError(e -> logger.error("[DDB getReports] error", e));
    }

    @Override
    public Mono<Void> applyApprovedEvent(String requestId, java.math.BigDecimal amount) {
        final String now = OffsetDateTime.now().toString();

        var key = Map.of("approvedId", AttributeValue.builder().s(PK_VALUE).build());

        var req = UpdateItemRequest.builder()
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

        return Mono.fromFuture(dynamo.updateItem(req))
                .doOnSuccess(ok -> logger.info("[DDB applyApprovedEvent] +1 and +{} OK (requestId={})", amount, requestId))
                .doOnError(e -> logger.error("[DDB applyApprovedEvent] error (requestId=" + requestId + ")", e))
                .then();
    }

}