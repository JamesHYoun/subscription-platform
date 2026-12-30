package com.jamesyoun.subscription.repository;

import com.jamesyoun.subscription.domain.BillingCycle;
import com.jamesyoun.subscription.domain.Subscription;
import com.jamesyoun.subscription.domain.SubscriptionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import java.util.ArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class InMemorySubscriptionRepositoryTest {

    private InMemorySubscriptionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemorySubscriptionRepository();
    }

    private Subscription createSubscription(UUID customerId) {
        return new Subscription(
                UUID.randomUUID(),
                customerId,
                new BigDecimal("19.99"),
                BillingCycle.MONTHLY,
                Instant.parse("2026-12-29T12:00:00Z"),
                SubscriptionStatus.ACTIVE
        );
    }

    @Test
    void insertedSubscriptionCanBeRetrieved() {
        Subscription subscription = createSubscription(UUID.randomUUID());

        repository.insert(subscription);

        assertEquals(
                subscription,
                repository.findById(subscription.subscriptionId())
                        .orElseThrow()
        );
    }

    @Test
    void duplicateInsertionIsRejected() {
        Subscription subscription = createSubscription(UUID.randomUUID());

        repository.insert(subscription);

        assertThrows(IllegalStateException.class,
                () -> repository.insert(subscription));
    }

    @Test
    void missingSubscriptionReturnsEmpty() {
        assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void findsSubscriptionsBelongingToCustomer() {
        UUID customerId = UUID.randomUUID();

        Subscription first = createSubscription(customerId);
        Subscription second = createSubscription(customerId);
        Subscription other = createSubscription(UUID.randomUUID());

        repository.insert(first);
        repository.insert(second);
        repository.insert(other);

        List<Subscription> results =
                repository.findByCustomerId(customerId);

        assertEquals(2, results.size());
        assertTrue(results.contains(first));
        assertTrue(results.contains(second));
    }

    @Test
    void updateCancelsSubscription() {
        Subscription subscription = createSubscription(UUID.randomUUID());

        repository.insert(subscription);

        repository.update(
                subscription.subscriptionId(),
                Subscription::cancel
        );

        assertEquals(
                SubscriptionStatus.CANCELLED,
                repository.findById(subscription.subscriptionId())
                        .orElseThrow().status()
        );
    }

    @Test
    void updatingMissingSubscriptionThrowsException() {
        assertThrows(NoSuchElementException.class,
                () -> repository.update(
                        UUID.randomUUID(),
                        Subscription::cancel
                ));
    }

    @Test
    void failedTransitionPreservesOriginalState() {
        Subscription subscription = createSubscription(UUID.randomUUID());

        repository.insert(subscription);

        assertThrows(IllegalStateException.class,
                () -> repository.update(
                        subscription.subscriptionId(),
                        current -> {
                            throw new IllegalStateException("Failure");
                        }
                ));

        assertEquals(
                subscription,
                repository.findById(subscription.subscriptionId())
                        .orElseThrow()
        );
    }

    @Test
    void concurrentUpdatesDoNotLoseChanges() throws Exception {
        int threadCount = 100;

        Subscription subscription =
                createSubscription(UUID.randomUUID());

        repository.insert(subscription);

        CyclicBarrier barrier = new CyclicBarrier(threadCount);

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(threadCount)) {

            List<Future<Void>> futures = new ArrayList<>();

            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {

                    barrier.await(10, TimeUnit.SECONDS);

                    repository.update(
                            subscription.subscriptionId(),
                            current -> new Subscription(
                                    current.subscriptionId(),
                                    current.customerId(),
                                    current.amount().add(BigDecimal.ONE),
                                    current.billingCycle(),
                                    current.nextBillingAt(),
                                    current.status()
                            )
                    );

                    return null;
                }));
            }

            for (Future<Void> future : futures) {
                future.get(15, TimeUnit.SECONDS);
            }
        }

        Subscription updated = repository
                .findById(subscription.subscriptionId())
                .orElseThrow();

        assertEquals(new BigDecimal("119.99"), updated.amount());
    }
}