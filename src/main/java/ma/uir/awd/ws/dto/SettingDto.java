package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record SettingDto(
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal vatRate,
        @NotNull @DecimalMin("0.0") BigDecimal lateFeeRate) { }
