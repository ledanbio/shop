package org.ledanbio.shop.user.repository;

import org.ledanbio.shop.user.model.entity.User;
import org.ledanbio.shop.user.model.enums.ROLE;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(ROLE role);
}
