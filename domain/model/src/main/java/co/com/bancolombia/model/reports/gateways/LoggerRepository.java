package co.com.bancolombia.model.reports.gateways;


public interface LoggerRepository {
    void info(String message, Object... args);
    void warn(String message, Object... args);
    void error(String message, Object... args);
}

