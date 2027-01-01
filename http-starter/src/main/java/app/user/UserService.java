package app.user;

import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.player.Player;
import app.repository.PlayerRepository;
import app.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
public class UserService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,100}$");

    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PlayerRepository playerRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.playerRepository = playerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<AppUser> getAll() {
        return userRepository.findAll();
    }

    @Transactional
    public AppUser create(String username, String rawPassword, AppUser.Role role) {
        String normalizedUsername = validateUsername(username);
        validatePassword(rawPassword);
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new ConflictException("Пользователь с таким username уже существует");
        }
        AppUser.Role targetRole = role == null ? AppUser.Role.USER : role;
        return userRepository.save(new AppUser(normalizedUsername, passwordEncoder.encode(rawPassword), targetRole));
    }

    private String validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("username не должно быть пустым");
        }
        String trimmed = username.trim();
        // Двоеточие запрещено в HTTP Basic (RFC 7617), иначе пользователь не сможет войти.
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                    "username должен содержать от 3 до 100 латинских букв, цифр, точек, подчёркиваний или дефисов (без двоеточия и пробелов)");
        }
        return trimmed;
    }

    private void validatePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("password не должно быть пустым");
        }
        if (rawPassword.length() < 4) {
            throw new ValidationException("password должен быть не короче 4 символов");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ValidationException("password не должен превышать 72 байта");
        }
    }

    @Transactional
    public AppUser changeRole(Long id, AppUser.Role role, Long currentUserId) {
        if (role == null) throw new ValidationException("role обязательна");
        if (id == null || id <= 0) throw new ValidationException("id должен быть положительным");

        // Блокируем строки администраторов, чтобы параллельно нельзя было снять роли
        // с двух администраторов и оставить систему без администратора.
        List<AppUser> admins = userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN);
        AppUser user = userRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id " + id + " не найден"));

        if (Objects.equals(user.getId(), currentUserId) && role != AppUser.Role.ADMIN) {
            throw new ConflictException("Нельзя снять роль администратора с собственной учётной записи");
        }
        if (user.getRole() == AppUser.Role.ADMIN && role != AppUser.Role.ADMIN) {
            long remainingAdmins = admins.stream()
                    .filter(a -> !Objects.equals(a.getId(), user.getId()))
                    .count();
            if (remainingAdmins == 0) {
                throw new ConflictException("Нельзя снять роль администратора с последнего администратора");
            }
        }
        user.setRole(role);
        return user;
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        if (id == null || id <= 0) throw new ValidationException("id должен быть положительным");

        List<AppUser> admins = userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN);
        AppUser user = userRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id " + id + " не найден"));

        if (Objects.equals(user.getId(), currentUserId)) {
            throw new ConflictException("Нельзя удалить собственную учётную запись");
        }
        if (user.getRole() == AppUser.Role.ADMIN) {
            long remainingAdmins = admins.stream()
                    .filter(a -> !Objects.equals(a.getId(), user.getId()))
                    .count();
            if (remainingAdmins == 0) {
                throw new ConflictException("Нельзя удалить последнего администратора");
            }
        }
        userRepository.delete(user);
    }

    @Transactional
    public Player assignOwner(Long playerId, Long userId) {
        if (playerId == null || playerId <= 0) throw new ValidationException("playerId должен быть положительным");
        if (userId == null || userId <= 0) throw new ValidationException("userId должен быть положительным");
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Игрок с id " + playerId + " не найден"));
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с id " + userId + " не найден"));
        playerRepository.findByOwnerId(userId).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), playerId)) {
                throw new ConflictException("У пользователя уже есть профиль игрока");
            }
        });
        player.setOwner(user);
        return player;
    }
}
