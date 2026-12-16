package com.safescan.backend.repository;

import com.safescan.backend.entity.ReceiverFeature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReceiverFeatureRepository extends JpaRepository<ReceiverFeature, UUID> {
    Optional<ReceiverFeature> findByReceiverProfileId(UUID receiverProfileId);
}
