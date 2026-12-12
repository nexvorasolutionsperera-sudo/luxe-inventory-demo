package lk.luxeretail.order;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateOrderRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{1,40}") String productId,
        @Min(1) @Max(10) int quantity) { }
