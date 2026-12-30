package com.jamesyoun.subscription.repository;

import com.jamesyoun.subscription.domain.Subscription;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

public interface SubscriptionRepository {

    void insert(Subscription subscription);

    Optional<Subscription> findById(UUID subscriptionId);

    List<Subscription> findByCustomerId(UUID customerId);

    Subscription update(
            UUID subscriptionId,
            UnaryOperator<Subscription> transition
    );
}