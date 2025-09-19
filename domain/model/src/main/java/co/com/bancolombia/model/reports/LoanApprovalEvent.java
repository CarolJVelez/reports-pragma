package co.com.bancolombia.model.reports;

import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class LoanApprovalEvent {
    private String requestId;
    private String status;
    private BigDecimal amount;
    private OffsetDateTime updatedAt;
}