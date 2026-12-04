package org.ledanbio.shop.user.repository;

import org.ledanbio.shop.user.model.entity.SavedAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface SavedAddressRepository extends JpaRepository<SavedAddress, Long> {
    List<SavedAddress> findByUserIdOrderByDefaultAddressDescCreatedAtDesc(Long userId);
    Optional<SavedAddress> findByIdAndUserId(Long id, Long userId);
    @Modifying
    @Transactional
    @Query("UPDATE SavedAddress a SET a.defaultAddress = false WHERE a.user.id = :userId")
    void clearDefaultForUser(@Param("userId") Long userId);
}
