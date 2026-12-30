package com.jamesyoun.subscription.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Subscription(
        UUID subscriptionId,
        UUID customerId,
        BigDecimal amount,
        BillingCycle billingCycle,
        Instant nextBillingAt,
        SubscriptionStatus status
) {

    public Subscription {
        Objects.requireNonNull(subscriptionId);
        Objects.requireNonNull(customerId);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(billingCycle);
        Objects.requireNonNull(nextBillingAt);
        Objects.requireNonNull(status);

        if (amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Subscription amount must be positive"
            );
        }
    }

    public Subscription cancel() {
        if (status == SubscriptionStatus.CANCELLED) {
            return this;
        }

        return new Subscription(
                subscriptionId,
                customerId,
                amount,
                billingCycle,
                nextBillingAt,
                SubscriptionStatus.CANCELLED
        );
    }

    public boolean isDueForRenewal(Instant now) {
        return status == SubscriptionStatus.ACTIVE
                && !nextBillingAt.isAfter(now);
    }
}