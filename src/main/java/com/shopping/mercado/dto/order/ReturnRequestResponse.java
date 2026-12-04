package com.shopping.mercado.dto.order;

import com.shopping.mercado.entity.enums.ReturnStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturnRequestResponse {
    private UUID returnId;
    private UUID orderId;
    private UUID customerId;
    private String reason;
    private ReturnStatus status;
    private String decisionNote;
    private LocalDateTime requestedAt;
    private LocalDateTime processedAt;
}
