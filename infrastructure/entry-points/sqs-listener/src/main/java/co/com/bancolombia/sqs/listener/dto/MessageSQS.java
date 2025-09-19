package co.com.bancolombia.sqs.listener.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class MessageSQS {
    private String loanId;
    private String fullName;
    private String status;
    private String email;
    private String observations;
    private OffsetDateTime updatedAt;
    private BigDecimal amount;
    private Integer loanTermMonths;
    private BigDecimal annualInterestRate;
}