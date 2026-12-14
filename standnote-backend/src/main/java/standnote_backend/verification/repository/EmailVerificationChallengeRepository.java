package standnote_backend.verification.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import standnote_backend.verification.entity.EmailVerificationChallenge;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailVerificationChallengeRepository extends JpaRepository<EmailVerificationChallenge, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM EmailVerificationChallenge c JOIN FETCH c.user WHERE c.id = :id")
    Optional<EmailVerificationChallenge> findByIdWithUserForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM EmailVerificationChallenge c JOIN FETCH c.user WHERE c.tokenHash = :tokenHash")
    Optional<EmailVerificationChallenge> findByTokenHashWithUserForUpdate(@Param("tokenHash") String tokenHash);

    Optional<EmailVerificationChallenge> findFirstByUserIdAndConsumedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(UUID userId);

    long countByUserIdAndCreatedAtAfter(UUID userId, Instant since);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE EmailVerificationChallenge c SET c.revokedAt = :now WHERE c.user.id = :userId AND c.consumedAt IS NULL AND c.revokedAt IS NULL")
    int revokeAllActiveByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
