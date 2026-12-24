package service;

import dao.UserDAO;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import model.User;

public final class AuthService {
    public sealed interface Session permits Customer, Admin {}
    public record Customer(int id, String name) implements Session {}
    public record Admin(int id, String name) implements Session {}

    private static final int ITERATIONS = 600_000;
    private static final String FORMAT = "pbkdf2-sha256";
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UserDAO users = new UserDAO();

    public void register(String name, String email, char[] password) throws SQLException {
        String fullName = name.strip();
        if (fullName.isEmpty() || fullName.length() > 100) {
            throw new IllegalArgumentException("Họ tên cần từ 1 đến 100 ký tự.");
        }
        String address = email.strip().toLowerCase(Locale.ROOT);
        if (address.length() > 100 || !address.matches("[^@\\s]+@[^@\\s.]+(?:\\.[^@\\s.]+)+")) {
            throw new IllegalArgumentException("Địa chỉ email không hợp lệ.");
        }
        if (password.length < 12 || password.length > 128) {
            throw new IllegalArgumentException("Mật khẩu cần từ 12 đến 128 ký tự.");
        }
        var user = new User();
        user.setFullName(fullName);
        user.setEmail(address);
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        var encoder = Base64.getEncoder();
        user.setPasswordHash(FORMAT + "$" + encoder.encodeToString(salt) + "$"
                + encoder.encodeToString(derive(password, salt)));
        try {
            if (users.insertUser(user) <= 0) throw new SQLException("Không lấy được mã tài khoản mới.");
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) throw new IllegalArgumentException("Email đã được sử dụng.");
            throw exception;
        }
    }

    public Optional<Customer> login(String email, char[] password) throws SQLException {
        return loginAccount(email, password).filter(Customer.class::isInstance).map(Customer.class::cast);
    }

    public Optional<Session> loginAccount(String email, char[] password) throws SQLException {
        String address = email.strip().toLowerCase(Locale.ROOT);
        if (address.isEmpty() || address.length() > 100 || password.length < 12 || password.length > 128) {
            return Optional.empty();
        }
        User user = users.getUserByEmail(address);
        if (user == null || !matches(password, user.getPasswordHash())) return Optional.empty();
        return switch (user.getAccountRole()) {
            case "CUSTOMER" -> Optional.of(new Customer(user.getUserID(), user.getFullName()));
            case "ADMIN" -> Optional.of(new Admin(user.getUserID(), user.getFullName()));
            default -> Optional.empty();
        };
    }

    private static boolean matches(char[] password, String stored) {
        if (stored == null) return false;
        String[] fields = stored.split("\\$", -1);
        if (fields.length != 3 || !FORMAT.equals(fields[0])) return false;
        try {
            var decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(fields[1]);
            byte[] hash = decoder.decode(fields[2]);
            return salt.length == 16 && hash.length == 32
                    && MessageDigest.isEqual(hash, derive(password, salt));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt) {
        var spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("PBKDF2 is unavailable", exception);
        } finally {
            spec.clearPassword();
        }
    }
}
