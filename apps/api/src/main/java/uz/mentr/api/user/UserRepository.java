package uz.mentr.api.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for the {@link User} entity.
 * Used primarily by the auth layer for login and token refresh.
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    /** Find a user by phone number (used for login). */
    Optional<User> findByPhone(String phone);

    /** Check if a phone number is already registered. */
    boolean existsByPhone(String phone);

    /**
     * Find an active user by phone — avoids loading deactivated accounts.
     */
    @Query("SELECT u FROM User u WHERE u.phone = :phone AND u.isActive = true")
    Optional<User> findActiveByPhone(@Param("phone") String phone);
}
