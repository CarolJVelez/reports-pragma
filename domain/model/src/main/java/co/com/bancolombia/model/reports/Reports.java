package co.com.bancolombia.model.reports;

import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Reports {

    private String approvedId;
    private long total;
    private BigDecimal totalAmount;
    private OffsetDateTime updatedDate;

}
