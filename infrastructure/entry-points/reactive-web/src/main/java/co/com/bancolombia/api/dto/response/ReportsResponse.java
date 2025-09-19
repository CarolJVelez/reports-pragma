package co.com.bancolombia.api.dto.response;

import lombok.*;

import java.math.BigDecimal;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class ReportsResponse {
    private String approvedId;
    private long totalApprovedLoans;
    private BigDecimal totalApprovedAmount;
    private String updatedDate;

}
