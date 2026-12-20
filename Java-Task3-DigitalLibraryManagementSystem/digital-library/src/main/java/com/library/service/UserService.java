package com.library.service;

import com.library.domain.FineStatus;
import com.library.domain.LoanStatus;
import com.library.domain.Role;
import com.library.domain.User;
import com.library.exception.BusinessRuleException;
import com.library.exception.NotFoundException;
import com.library.repository.FineRepository;
import com.library.repository.LoanRepository;
import com.library.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Business logic for user registration and admin member management.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final FineRepository fineRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(
            UserRepository userRepository,
            LoanRepository loanRepository,
            FineRepository fineRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.loanRepository = loanRepository;
        this.fineRepository = fineRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public User registerMember(String name, String email, String username, String rawPassword, String confirmPassword) {
        String cleanEmail = email.trim().toLowerCase();
        String cleanUsername = username.trim();

        if (!rawPassword.equals(confirmPassword)) {
            throw new BusinessRuleException("Passwords do not match.");
        }
        if (userRepository.existsByUsername(cleanUsername)) {
            throw new BusinessRuleException("Username '" + cleanUsername + "' is already taken.");
        }
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new BusinessRuleException("Email '" + cleanEmail + "' is already registered.");
        }

        User user = new User(
                name.trim(),
                cleanEmail,
                cleanUsername,
                passwordEncoder.encode(rawPassword),
                Role.USER,
                true,
                Instant.now(clock)
        );
        return userRepository.save(user);
    }

    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found: " + username));
    }

    public User getById(Long id) {
        return userRepository.findById(Objects.requireNonNull(id, "id must not be null"))
                .orElseThrow(() -> new NotFoundException("Member not found: " + id));
    }

    public List<User> searchMembers(String keyword) {
        return userRepository.searchMembers(Role.USER, keyword == null ? "" : keyword.trim());
    }

    @Transactional
    public void toggleEnabled(Long memberId, String currentAdminUsername) {
        User target = getById(memberId);
        if (target.getUsername().equals(currentAdminUsername)) {
            throw new BusinessRuleException("You cannot disable your own admin account.");
        }
        target.setEnabled(!target.isEnabled());
        userRepository.save(target);
    }

    @Transactional
    public void deleteMember(Long memberId, String currentAdminUsername) {
        User target = getById(memberId);
        if (target.getUsername().equals(currentAdminUsername)) {
            throw new BusinessRuleException("You cannot delete your own admin account.");
        }
        if (loanRepository.countByMemberIdAndStatus(memberId, LoanStatus.ACTIVE) > 0) {
            throw new BusinessRuleException("Cannot delete member with active loans. Disable the account instead.");
        }
        if (fineRepository.existsByMemberIdAndStatus(memberId, FineStatus.UNPAID)) {
            throw new BusinessRuleException("Cannot delete member with unpaid fines. Disable the account instead.");
        }
        userRepository.delete(Objects.requireNonNull(target, "target must not be null"));
    }
}
