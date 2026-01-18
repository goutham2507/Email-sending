package com.example.passwordreset.service;

import com.example.passwordreset.entity.PasswordResetOtp;
import com.example.passwordreset.entity.User;
import com.example.passwordreset.repository.PasswordResetOtpRepository;
import com.example.passwordreset.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PasswordResetService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetOtpRepository otpRepository;

    @Autowired
    private EmailService emailService;

    @Value("${otp.expiry.minutes:5}")
    private int otpExpiryMinutes;

    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public String initiatePasswordReset(String email) {
        // Check if user exists
        Optional<User> userOptional = userRepository.findByEmail(email);
        if (!userOptional.isPresent()) {
            throw new RuntimeException("User with email " + email + " not found");
        }

        // Mark all previous OTPs as used for this email
        otpRepository.markAllAsUsedByEmail(email);

        // Generate 6-digit OTP
        String otp = generateOtp();

        // Calculate expiry time (5 minutes from now)
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpiryMinutes);

        // Save OTP to database
        PasswordResetOtp resetOtp = new PasswordResetOtp(email, otp, expiresAt);
        otpRepository.save(resetOtp);

        // Send OTP via email
        try {
            emailService.sendOtpEmail(email, otp);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send OTP email. Please try again later.", e);
        }

        // For testing: Print OTP to console
        System.out.println("========================================");
        System.out.println("OTP GENERATED FOR TESTING:");
        System.out.println("Email: " + email);
        System.out.println("OTP: " + otp);
        System.out.println("Expires at: " + expiresAt);
        System.out.println("========================================");

        return "OTP sent successfully to " + email;
    }

    public boolean verifyOtp(String email, String otp) {
        Optional<PasswordResetOtp> otpOptional = otpRepository.findByEmailAndOtpAndIsUsedFalse(email, otp);

        if (!otpOptional.isPresent()) {
            return false;
        }

        PasswordResetOtp resetOtp = otpOptional.get();

        // Check if OTP is expired
        if (resetOtp.isExpired()) {
            return false;
        }

        return true;
    }

    @Transactional
    public String resetPassword(String email, String otp, String newPassword) {
        // Verify OTP first
        Optional<PasswordResetOtp> otpOptional = otpRepository.findByEmailAndOtpAndIsUsedFalse(email, otp);

        if (!otpOptional.isPresent()) {
            throw new RuntimeException("Invalid OTP");
        }

        PasswordResetOtp resetOtp = otpOptional.get();

        // Check if OTP is expired
        if (resetOtp.isExpired()) {
            throw new RuntimeException("OTP has expired");
        }

        // Get user
        Optional<User> userOptional = userRepository.findByEmail(email);
        if (!userOptional.isPresent()) {
            throw new RuntimeException("User not found");
        }

        User user = userOptional.get();
        System.out.println(newPassword);
        // Hash and update password
        String hashedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(hashedPassword);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        // Mark OTP as used
        resetOtp.setIsUsed(true);
        otpRepository.save(resetOtp);

        return "Password reset successfully";
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Delete ONLY expired OTPs from the table
     * OTPs are deleted 7 minutes after creation (5 min validity + 2 min buffer)
     */
    @Transactional
    public void cleanupExpiredOtps() {
        // Current time
        LocalDateTime now = LocalDateTime.now();

        // Threshold = current time - 2 minutes
        // This means: delete OTPs where expiresAt is MORE THAN 2 minutes in the past
        // Example: If now is 10:10, threshold is 10:08
        //          Delete OTPs where expiresAt < 10:08
        //          This means OTPs that expired at 10:07, 10:06, 10:05, etc.
        LocalDateTime deletionThreshold = now.minusMinutes(2);

        // Log what we're about to delete
        otpRepository.countExpiredOtps(deletionThreshold);



        // Only delete if there are OTPs to delete


        // Perform deletion
        otpRepository.deleteExpiredOtps(deletionThreshold);


    }

    private String generateOtp() {
        int otp = 100000 + secureRandom.nextInt(900000);
        return String.valueOf(otp);
    }
}