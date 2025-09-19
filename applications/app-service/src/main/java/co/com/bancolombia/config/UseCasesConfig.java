package co.com.bancolombia.config;



import co.com.bancolombia.model.reports.gateways.LoggerRepository;
import co.com.bancolombia.model.reports.gateways.ReportsRepository;
import co.com.bancolombia.usecase.reports.ReportsCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCasesConfig {

    @Bean
    public ReportsCase reportsCase(
            ReportsRepository reportsRepository,
            LoggerRepository logger
    ) {
        return new ReportsCase(reportsRepository, logger);
    }


}
