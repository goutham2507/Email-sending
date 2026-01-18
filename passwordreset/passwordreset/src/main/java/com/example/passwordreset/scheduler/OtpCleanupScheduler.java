package com.example.passwordreset.scheduler;

import com.example.passwordreset.service.PasswordResetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OtpCleanupScheduler {

    @Autowired
    private PasswordResetService passwordResetService;

    /**
     * Cleanup expired OTPs every hour
     * Cron: 0 0 * * * * = Every hour at minute 0
     */
    @Scheduled(cron = "0 */10 * * * *")
    public void cleanupExpiredOtps() {
        passwordResetService.cleanupExpiredOtps();
    }
}