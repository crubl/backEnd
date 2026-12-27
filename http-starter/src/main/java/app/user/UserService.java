package app.user;

import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.player.Player;
import app.player.PlayerService;
import app.repository.PlayerRepository;
import app.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {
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
        if (username == null || username.isBlank()) throw new ValidationException("username не должно быть пустым");
        if (rawPassword == null || rawPassword.isBlank()) throw new ValidationException("password не должно быть пустым");
        if (rawPassword.length() < 4) throw new ValidationException("password должен быть не короче 4 символов");
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Пользователь с таким username уже существует");
        }
        AppUser.Role targetRole = role == null ? AppUser.Role.USER : role;
        return userRepository.save(new AppUser(username.trim(), passwordEncoder.encode(rawPassword), targetRole));
    }

    @Transactional
    public AppUser changeRole(Long id, AppUser.Role role) {
        if (role == null) throw new ValidationException("role обязательна");
        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id " + id + " не найден"));
        user.setRole(role);
        return user;
    }

    @Transactional
    public void delete(Long id) {
        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id " + id + " не найден"));
        userRepository.delete(user);
    }

    @Transactional
    public Player assignOwner(Long playerId, Long userId) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Игрок с id " + playerId + " не найден"));
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с id " + userId + " не найден"));
        playerRepository.findByOwnerId(userId).ifPresent(existing -> {
            if (!java.util.Objects.equals(existing.getId(), playerId)) {
                throw new ConflictException("У пользователя уже есть профиль игрока");
            }
        });
        player.setOwner(user);
        return player;
    }
}
