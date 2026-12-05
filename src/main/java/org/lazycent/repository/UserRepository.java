package org.lazycent.repository;

import org.lazycent.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.lazycent.model.Family;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    /**
     * Композитний пошук — надійніший за findByProviderId, бо враховує і провайдера.
     * Використовується в OAuth2 для ідентифікації користувача.
     */
    Optional<User> findByProviderAndProviderId(String provider, String providerId);

    /**
     * @deprecated Використовуйте {@link #findByProviderAndProviderId(String, String)}.
     * Залишено для сумісності.
     */
    @Deprecated
    Optional<User> findByProviderId(String providerId);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.preferredLanguage = :language WHERE u.id = :id")
    void updatePreferredLanguage(@Param("id") Long id, @Param("language") String language);

    List<User> findByFamily(Family family);
}