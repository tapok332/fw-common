package kh.karazin.foodwise.common.dto.internal;

import kh.karazin.foodwise.common.money.Money;

import java.util.UUID;

/**
 * Wire contract returned by {@code POST /internal/payments/stripe-intent} in
 * payment-service. Consumed by order-service (and any other future caller).
 *
 * @param paymentId       payment-service internal id (UUID)
 * @param paymentIntentId Stripe identifier (`pi_...`)
 * @param clientSecret    Stripe client secret — pass to Stripe.js
 *                        ({@code stripe.confirmPayment(clientSecret, ...)})
 * @param status          mapped payment status (PENDING / REQUIRES_ACTION / ...)
 * @param amount          payment amount (minor units + ISO 4217 currency)
 */
public record InternalPaymentIntentDto(
        UUID paymentId,
        String paymentIntentId,
        String clientSecret,
        String status,
        Money amount
) {}
