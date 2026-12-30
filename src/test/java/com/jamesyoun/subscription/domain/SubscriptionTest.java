package com.jamesyoun.subscription.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SubscriptionTest {

    private static final Instant NOW =
            Instant.parse("2026-12-28T12:00:00Z");

    private Subscription createSubscription(SubscriptionStatus status) {
        return new Subscription(
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("19.99"),
                BillingCycle.MONTHLY,
                NOW,
                status
        );
    }

    @Test
    void cancellationPreservesOriginalSubscription() {
        Subscription original =
                createSubscription(SubscriptionStatus.ACTIVE);

        Subscription cancelled = original.cancel();

        assertEquals(SubscriptionStatus.ACTIVE, original.status());
        assertEquals(SubscriptionStatus.CANCELLED, cancelled.status());
        assertNotSame(original, cancelled);
    }

    @Test
    void cancellationIsIdempotent() {
        Subscription subscription =
                createSubscription(SubscriptionStatus.ACTIVE);

        assertEquals(
                subscription.cancel(),
                subscription.cancel().cancel()
        );
    }

    @Test
    void cancellingAlreadyCancelledSubscriptionReturnsSameInstance() {
        Subscription subscription =
                createSubscription(SubscriptionStatus.CANCELLED);

        assertSame(subscription, subscription.cancel());
    }

    @Test
    void activeSubscriptionIsEligibleWhenDue() {
        Subscription subscription =
                createSubscription(SubscriptionStatus.ACTIVE);

        assertTrue(subscription.isDueForRenewal(NOW));
    }

    @Test
    void activeSubscriptionIsNotEligibleBeforeDueDate() {
        Subscription subscription =
                createSubscription(SubscriptionStatus.ACTIVE);

        assertFalse(subscription.isDueForRenewal(NOW.minusSeconds(1)));
    }

    @Test
    void cancelledSubscriptionCannotRenew() {
        Subscription subscription =
                createSubscription(SubscriptionStatus.CANCELLED);

        assertFalse(subscription.isDueForRenewal(NOW));
    }

    @Test
    void suspendedSubscriptionCannotRenew() {
        Subscription subscription =
                createSubscription(SubscriptionStatus.SUSPENDED);

        assertFalse(subscription.isDueForRenewal(NOW));
    }

    @Test
    void pastDueSubscriptionCannotRenewNormally() {
        Subscription subscription =
                createSubscription(SubscriptionStatus.PAST_DUE);

        assertFalse(subscription.isDueForRenewal(NOW));
    }

    @Test
    void zeroAmountIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Subscription(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        BigDecimal.ZERO,
                        BillingCycle.MONTHLY,
                        NOW,
                        SubscriptionStatus.ACTIVE
                )
        );
    }

    @Test
    void negativeAmountIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Subscription(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new BigDecimal("-19.99"),
                        BillingCycle.MONTHLY,
                        NOW,
                        SubscriptionStatus.ACTIVE
                )
        );
    }
}