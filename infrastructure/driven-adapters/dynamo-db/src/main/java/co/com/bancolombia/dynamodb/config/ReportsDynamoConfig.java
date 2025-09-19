package co.com.bancolombia.dynamodb.config;

import co.com.bancolombia.dynamodb.ReportsDynamoRepository;
import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.model.reports.gateways.ReportsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.dynamodb.DynamoDbAsyncClient;

@Configuration
@RequiredArgsConstructor
public class ReportsDynamoConfig {

    private final DynamoDbAsyncClient dynamo;
    private final LoggerRepository logger;

    @Bean
    public ReportsRepository reportsRepository(
            @Value("${app.dynamo.countersTable:approved_loans}") String tableName) {
        return new ReportsDynamoRepository(dynamo, logger, tableName);
    }
}