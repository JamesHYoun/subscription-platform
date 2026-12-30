package com.jamesyoun.subscription.repository;

import com.jamesyoun.subscription.domain.Subscription;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

@Repository
public class InMemorySubscriptionRepository
        implements SubscriptionRepository {

    private final ConcurrentHashMap<UUID, Subscription> subscriptions =
            new ConcurrentHashMap<>();

    @Override
    public void insert(Subscription subscription) {

        Subscription existing = subscriptions.putIfAbsent(
                subscription.subscriptionId(),
                subscription
        );

        if (existing != null) {
            throw new IllegalStateException(
                    "Subscription already exists"
            );
        }
    }

    @Override
    public Optional<Subscription> findById(UUID subscriptionId) {
        return Optional.ofNullable(
                subscriptions.get(subscriptionId)
        );
    }

    @Override
    public List<Subscription> findByCustomerId(UUID customerId) {
        return subscriptions.values()
                .stream()
                .filter(s -> s.customerId().equals(customerId))
                .toList();
    }

    @Override
    public Subscription update(
            UUID subscriptionId,
            UnaryOperator<Subscription> transition) {

        return subscriptions.compute(subscriptionId, (id, current) -> {

            if (current == null) {
                throw new NoSuchElementException(
                        "Subscription not found"
                );
            }

            Subscription updated =
                    Objects.requireNonNull(transition.apply(current));

            if (!updated.subscriptionId().equals(id)) {
                throw new IllegalArgumentException(
                        "Subscription ID cannot change"
                );
            }

            return updated;
        });
    }
}