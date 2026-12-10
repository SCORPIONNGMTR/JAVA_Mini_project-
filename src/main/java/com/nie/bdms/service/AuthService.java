package com.nie.bdms.service;

import com.nie.bdms.exception.BdmsException;
import com.nie.bdms.exception.ValidationException;
import com.nie.bdms.model.Donor;
import com.nie.bdms.model.UserAccount;
import com.nie.bdms.model.UserRole;
import com.nie.bdms.repository.FileDonorRepository;
import com.nie.bdms.repository.FileUserAccountRepository;
import com.nie.bdms.util.ValidationUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages role-based authentication, CSV user accounts with salted SHA-256 passwords,
 * and in-memory bearer session tokens across Admin, Donor, Requester, and Hospital Staff roles.
 */
public class AuthService {
    private static final long SESSION_TTL_SECONDS = 8 * 60 * 60; // 8 hours
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    public record AuthSession(
            String token,
            String userId,
            UserRole role,
            String username,
            String fullName,
            String phoneNumber,
            String linkedDonorId,
            String hospitalName,
            String city,
            Instant expiresAt
    ) {
    }

    private final FileUserAccountRepository userRepo;
    private final FileDonorRepository donorRepo;
    private final String adminUsername;
    private final String adminPassword;
    private final Map<String, AuthSession> activeSessions = new ConcurrentHashMap<>();

    public AuthService() {
        this(null, null,
                System.getenv().getOrDefault("BDMS_ADMIN_USER", "admin"),
                System.getenv().getOrDefault("BDMS_ADMIN_PASS", "nie2026"));
    }

    public AuthService(String adminUsername, String adminPassword) {
        this(null, null, adminUsername, adminPassword);
    }

    public AuthService(FileUserAccountRepository userRepo, FileDonorRepository donorRepo) {
        this(userRepo, donorRepo,
                System.getenv().getOrDefault("BDMS_ADMIN_USER", "admin"),
                System.getenv().getOrDefault("BDMS_ADMIN_PASS", "nie2026"));
    }

    public AuthService(FileUserAccountRepository userRepo,
                       FileDonorRepository donorRepo,
                       String adminUsername,
                       String adminPassword) {
        this.userRepo = userRepo;
        this.donorRepo = donorRepo;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    public void seedDefaultAccountsIfEmpty() {
        if (userRepo == null || userRepo.count() > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String demoDonorId = (donorRepo != null && donorRepo.findById("DNR-1001").isPresent()) ? "DNR-1001" : "";
        userRepo.save(new UserAccount(
                "USR-DEMO-DONOR",
                UserRole.DONOR,
                "8660238809",
                "Jagadeesh J A",
                "8660238809",
                hashPassword("donor2026"),
                demoDonorId,
                "",
                "Mysuru",
                now
        ));
        userRepo.save(new UserAccount(
                "USR-DEMO-REQ",
                UserRole.REQUESTER,
                "9845123450",
                "Suresh Nayak",
                "9845123450",
                hashPassword("patient2026"),
                "",
                "",
                "Mysuru",
                now
        ));
        userRepo.save(new UserAccount(
                "USR-DEMO-HOSP",
                UserRole.HOSPITAL_STAFF,
                "jss.mysuru",
                "Dr. Kavitha R",
                "9845001100",
                hashPassword("hospital2026"),
                "",
                "JSS Hospital",
                "Mysuru",
                now
        ));
    }

    /**
     * Legacy Admin login entrypoint retained for backwards compatibility.
     */
    public String login(String username, String password) {
        return loginWithRole(UserRole.ADMIN, username, password).token();
    }

    public AuthSession loginWithRole(UserRole role, String identifier, String password) {
        if (role == null) {
            throw new ValidationException("User role is required.");
        }
        if (identifier == null || identifier.isBlank() || password == null || password.isEmpty()) {
            throw new BdmsException("Username/ID and password are required.", 401);
        }

        if (role == UserRole.ADMIN) {
            if (!adminUsername.equals(identifier.trim()) || !adminPassword.equals(password)) {
                throw new BdmsException("Invalid administrator username or password.", 401);
            }
            return createSession("ADMIN", UserRole.ADMIN, adminUsername, "System Administrator", "", "", "", "Mysuru");
        }

        if (userRepo == null) {
            throw new BdmsException("User account store is not configured.", 500);
        }

        UserAccount account = userRepo.findByRoleAndIdentifier(role, identifier)
                .orElseThrow(() -> new BdmsException(
                        "No " + role.getDisplayName() + " account found for '" + identifier.trim()
                                + "'. Use 'New User / Set Password' to create one.", 401));

        if (!verifyPassword(password, account.getPasswordHash())) {
            throw new BdmsException("Incorrect password for " + role.getDisplayName() + " account.", 401);
        }

        return createSession(
                account.getId(),
                account.getRole(),
                account.getUsername(),
                account.getFullName(),
                account.getPhoneNumber(),
                account.getLinkedDonorId(),
                account.getHospitalName(),
                account.getCity()
        );
    }

    public void validateNewAccountInput(UserRole role,
                                        String username,
                                        String password,
                                        String fullName,
                                        String phoneNumber,
                                        String hospitalName) {
        if (role == null || role == UserRole.ADMIN) {
            throw new ValidationException("Self-registration is supported for Donor, Requester, and Hospital Staff roles.");
        }
        ValidationUtil.requireNonBlank(fullName, "Full name");
        String validPhone = ValidationUtil.validatePhone(phoneNumber);
        validatePasswordStrength(password);

        if (role == UserRole.HOSPITAL_STAFF) {
            ValidationUtil.requireNonBlank(hospitalName, "Hospital / Blood Bank name");
        }
        if (userRepo == null) {
            throw new BdmsException("User account store is not configured.", 500);
        }
        String effectiveUsername = (username == null || username.isBlank()) ? validPhone : username.trim();
        if (userRepo.findByRoleAndIdentifier(role, effectiveUsername).isPresent()
                || userRepo.findByRoleAndIdentifier(role, validPhone).isPresent()) {
            throw new ValidationException("An account for this " + role.getDisplayName()
                    + " already exists. Please sign in instead.");
        }
    }

    public AuthSession createAccountAndLogin(UserRole role,
                                             String username,
                                             String password,
                                             String fullName,
                                             String phoneNumber,
                                             String linkedDonorId,
                                             String hospitalName,
                                             String city) {
        validateNewAccountInput(role, username, password, fullName, phoneNumber, hospitalName);

        String validName = fullName.trim();
        String validPhone = ValidationUtil.validatePhone(phoneNumber);
        String effectiveUsername = (username == null || username.isBlank()) ? validPhone : username.trim();
        String safeCity = city == null ? "" : city.trim();
        String safeHospital = hospitalName == null ? "" : hospitalName.trim();
        String safeDonorId = linkedDonorId == null ? "" : linkedDonorId.trim();

        if (!safeDonorId.isBlank() && userRepo.findByRoleAndIdentifier(role, safeDonorId).isPresent()) {
            throw new ValidationException("Donor " + safeDonorId + " already has a password set. Please sign in.");
        }

        String id = "USR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        UserAccount account = new UserAccount(
                id,
                role,
                effectiveUsername,
                validName,
                validPhone,
                hashPassword(password),
                safeDonorId,
                safeHospital,
                safeCity,
                LocalDateTime.now()
        );
        userRepo.save(account);

        return createSession(
                account.getId(),
                account.getRole(),
                account.getUsername(),
                account.getFullName(),
                account.getPhoneNumber(),
                account.getLinkedDonorId(),
                account.getHospitalName(),
                account.getCity()
        );
    }

    public AuthSession claimDonorAccountAndLogin(Donor donor, String username, String password) {
        if (donor == null) {
            throw new ValidationException("Donor profile is required.");
        }
        return createAccountAndLogin(
                UserRole.DONOR,
                (username == null || username.isBlank()) ? donor.getPhoneNumber() : username,
                password,
                donor.getFullName(),
                donor.getPhoneNumber(),
                donor.getId(),
                "",
                donor.getCity()
        );
    }

    private AuthSession createSession(String userId,
                                      UserRole role,
                                      String username,
                                      String fullName,
                                      String phoneNumber,
                                      String linkedDonorId,
                                      String hospitalName,
                                      String city) {
        String token = UUID.randomUUID().toString();
        AuthSession session = new AuthSession(
                token,
                userId,
                role,
                username,
                fullName,
                phoneNumber,
                linkedDonorId,
                hospitalName,
                city,
                Instant.now().plusSeconds(SESSION_TTL_SECONDS)
        );
        activeSessions.put(token, session);
        return session;
    }

    public Optional<AuthSession> getSession(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        AuthSession session = activeSessions.get(token);
        if (session == null) {
            return Optional.empty();
        }
        if (Instant.now().isAfter(session.expiresAt())) {
            activeSessions.remove(token);
            return Optional.empty();
        }
        return Optional.of(session);
    }

    public boolean isValidToken(String token) {
        return getSession(token).isPresent();
    }

    public AuthSession requireRole(String token, UserRole... allowedRoles) {
        AuthSession session = getSession(token)
                .orElseThrow(() -> new BdmsException("Authentication required. Please sign in.", 401));
        boolean matches = Arrays.stream(allowedRoles).anyMatch(r -> r == session.role());
        if (!matches) {
            throw new BdmsException("Access denied for role " + session.role().getDisplayName() + ".", 403);
        }
        return session;
    }

    public void requireValidAdmin(String token) {
        AuthSession session = getSession(token)
                .orElseThrow(() -> new BdmsException("Administrator authentication required.", 401));
        if (session.role() != UserRole.ADMIN) {
            throw new BdmsException("Administrator privileges required.", 403);
        }
    }

    public void logout(String token) {
        if (token != null) {
            activeSessions.remove(token);
        }
    }

    public String getAdminUsername() {
        return adminUsername;
    }

    private static void validatePasswordStrength(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
    }

    private static String hashPassword(String rawPassword) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] digest = sha256(salt, rawPassword);
        HexFormat hex = HexFormat.of();
        return hex.formatHex(salt) + ":" + hex.formatHex(digest);
    }

    private static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || !storedHash.contains(":")) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        try {
            HexFormat hex = HexFormat.of();
            byte[] salt = hex.parseHex(parts[0]);
            byte[] expected = hex.parseHex(parts[1]);
            byte[] actual = sha256(salt, rawPassword);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] sha256(byte[] salt, String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            return md.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", ex);
        }
    }
}
