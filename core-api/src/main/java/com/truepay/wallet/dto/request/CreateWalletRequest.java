package com.truepay.wallet.dto.request;

import com.truepay.wallet.enums.Currency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateWalletRequest {

    @NotNull(message = "Currency is required")
    private Currency currency;

    @Size(max = 100, message = "Wallet name must not exceed 100 characters")
    private String name;
}
