package com.example.ecommerce.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CheckoutRequest(@NotNull UUID shippingAddressId, @Size(max = 50) String voucherCode) {
}
