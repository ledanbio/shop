package org.ledanbio.shop.repository;

import org.ledanbio.shop.model.entity.User;
import org.ledanbio.shop.model.enums.ROLE;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(ROLE role);
}
