package app.user;

import app.exception.ConflictException;
import app.exception.ValidationException;
import app.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AppUser register(String username, String rawPassword) {
        if (username == null || username.isBlank()) throw new ValidationException("username не должно быть пустым");
        if (rawPassword == null || rawPassword.isBlank()) throw new ValidationException("password не должно быть пустым");
        if (rawPassword.length() < 4) throw new ValidationException("password должен быть не короче 4 символов");
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Пользователь с таким username уже существует");
        }
        AppUser user = new AppUser(username.trim(), passwordEncoder.encode(rawPassword), AppUser.Role.USER);
        return userRepository.save(user);
    }
}
