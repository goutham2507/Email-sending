package com.example.passwordreset.repository;

import com.example.passwordreset.entity.PasswordResetOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PasswordResetOtpRepository extends JpaRepository<PasswordResetOtp, Long> {

    Optional<PasswordResetOtp> findByEmailAndOtpAndIsUsedFalse(String email, String otp);

    Optional<PasswordResetOtp> findFirstByEmailOrderByCreatedAtDesc(String email);

    @Modifying
    @Query("UPDATE PasswordResetOtp p SET p.isUsed = true WHERE p.email = :email AND p.isUsed = false")
    void markAllAsUsedByEmail(@Param("email") String email);

    /**
     * Delete ONLY OTPs that:
     * 1. Have expired (expiresAt < now)
     * 2. AND have been expired for at least 2 minutes (expiresAt < now - 2 minutes)
     */
    @Modifying
    @Query("DELETE FROM PasswordResetOtp p WHERE p.expiresAt < :expiryThreshold AND p.expiresAt IS NOT NULL")
    int deleteExpiredOtps(@Param("expiryThreshold") LocalDateTime expiryThreshold);

    @Query("SELECT COUNT(p) FROM PasswordResetOtp p WHERE p.expiresAt < :expiryThreshold AND p.expiresAt IS NOT NULL")
    long countExpiredOtps(@Param("expiryThreshold") LocalDateTime expiryThreshold);
}