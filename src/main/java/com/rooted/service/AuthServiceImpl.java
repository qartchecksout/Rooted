package com.rooted.service;

import com.rooted.dao.UserDAO;
import com.rooted.exception.AuthenticationException;
import com.rooted.exception.DataAccessException;
import com.rooted.exception.ValidationException;
import com.rooted.model.User;
import com.rooted.util.PasswordUtil;

import javax.sql.DataSource;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Default implementation of {@link AuthService}.
 */
public class AuthServiceImpl extends AbstractBaseService implements AuthService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,30}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");

    private final UserDAO userDAO;

    public AuthServiceImpl() {
        this(null, new UserDAO());
    }

    public AuthServiceImpl(DataSource dataSource, UserDAO userDAO) {
        super(dataSource);
        this.userDAO = userDAO;
    }

    @Override
    public User authenticate(String usernameOrEmail, String password) {
        String identifier = normalize(usernameOrEmail);
        if (identifier.isEmpty() || password == null || password.isEmpty()) {
            throw new ValidationException("Please provide both your username/email and password.");
        }

        Optional<User> userOpt = executeQuery(() ->
                identifier.contains("@")
                        ? userDAO.findByEmail(identifier)
                        : userDAO.findByUsername(identifier),
                "A database error occurred. Please verify database connectivity.");

        if (userOpt.isEmpty()) {
            throw new AuthenticationException("Invalid username/email or password.");
        }

        User user = userOpt.get();
        if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username/email or password.");
        }

        return user;
    }

    @Override
    public User register(String username, String email, String password, String confirmPassword, String bio) {
        String cleanUsername = normalize(username);
        String cleanEmail = normalize(email);
        String cleanBio = normalize(bio);

        if (!USERNAME_PATTERN.matcher(cleanUsername).matches()) {
            throw new ValidationException(
                    "Username must be 3-30 characters long and contain only letters, numbers, and underscores.");
        }

        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new ValidationException("Please enter a valid email address.");
        }

        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }

        if (!password.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match.");
        }

        executeQuery(() -> {
            if (userDAO.findByUsername(cleanUsername).isPresent()) {
                throw new ValidationException(
                        "The username '" + cleanUsername + "' is already taken. Please pick another.");
            }
            if (userDAO.findByEmail(cleanEmail).isPresent()) {
                throw new ValidationException(
                        "An account with email '" + cleanEmail + "' already exists. Please login instead.");
            }
            return null;
        }, "A database error occurred. Please make sure the database is running and try again.");

        String passwordHash = PasswordUtil.hashPassword(password);
        User newUser = new User(cleanUsername, cleanEmail, passwordHash);
        if (!cleanBio.isEmpty()) {
            newUser.setBio(cleanBio);
        }

        boolean saved = executeQuery(() -> userDAO.save(newUser),
                "A database error occurred. Please make sure the database is running and try again.");

        if (!saved || newUser.getId() <= 0) {
            throw new DataAccessException("Registration could not be completed. Please try again.", null);
        }

        return newUser;
    }
}
