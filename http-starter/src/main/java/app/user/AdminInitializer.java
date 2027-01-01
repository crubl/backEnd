package app.user;

import app.exception.ConflictException;
import app.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Создаёт начального администратора только при явно заданных через окружение
 * APP_ADMIN_USERNAME и APP_ADMIN_PASSWORD. Пароль в репозитории не хранится.
 */
@Component
public class AdminInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserService userService;
    private final String adminUsername;
    private final String adminPassword;

    public AdminInitializer(UserService userService,
                            @Value("${app.admin.username:}") String adminUsername,
                            @Value("${app.admin.password:}") String adminPassword) {
        this.userService = userService;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminUsername == null || adminUsername.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            log.warn("Начальный администратор не создан: задайте APP_ADMIN_USERNAME и APP_ADMIN_PASSWORD для первого запуска");
            return;
        }
        try {
            AppUser created = userService.create(adminUsername, adminPassword, AppUser.Role.ADMIN);
            log.info("Создана учётная запись администратора '{}'", created.getUsername());
        } catch (ConflictException | DataIntegrityViolationException e) {
            log.info("Учётная запись администратора '{}' уже существует, создание пропущено", adminUsername.trim());
        } catch (ValidationException e) {
            log.error("Не удалось создать администратора: {}", e.getMessage());
        }
    }
}
