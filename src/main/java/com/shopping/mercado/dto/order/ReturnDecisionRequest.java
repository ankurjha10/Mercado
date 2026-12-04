package com.shopping.mercado.dto.order;

import com.shopping.mercado.entity.enums.ReturnStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReturnDecisionRequest {
    @NotNull(message = "Return status is required")
    private ReturnStatus status;

    private String decisionNote;
}
