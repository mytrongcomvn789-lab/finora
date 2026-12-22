package vn.finora.wallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import vn.finora.common.validation.Texts;
import vn.finora.wallet.entity.WalletType;

public record CreateWalletRequest(
        @NotBlank @Size(max = 100, message = "Tối đa {max} ký tự") String name,
        @NotNull WalletType type,
        @Size(max = 500, message = "Tối đa {max} ký tự") String description,
        BigDecimal initialBalance) {

    public CreateWalletRequest {
        name = Texts.blankToNull(name);
        description = Texts.blankToNull(description);
        initialBalance = initialBalance == null ? BigDecimal.ZERO : initialBalance;
    }
}
