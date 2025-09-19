package co.com.bancolombia.dynamodb;

import lombok.*;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@DynamoDbBean
public class ReportsEntity {

    private String approvedId;
    private long totalApprovedLoans;
    private BigDecimal totalApprovedAmount;
    private OffsetDateTime updatedDate;

    @DynamoDbPartitionKey
    public String getApprovedId() {
        return approvedId;
    }


}
