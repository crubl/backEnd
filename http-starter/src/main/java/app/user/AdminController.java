package app.user;

import app.exception.ValidationException;
import app.player.Player;
import app.security.AppUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {
    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    public record CreateUserRequest(
            @NotBlank String username,
            @NotBlank String password,
            String role) {}

    @GetMapping("/users")
    public List<UserDto> getAllUsers() {
        return userService.getAll().stream()
                .map(u -> new UserDto(u.getId(), u.getUsername(), u.getRole().name()))
                .toList();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto createUser(@Valid @RequestBody CreateUserRequest req) {
        AppUser.Role role = parseRole(req.role(), AppUser.Role.USER);
        AppUser u = userService.create(req.username(), req.password(), role);
        return new UserDto(u.getId(), u.getUsername(), u.getRole().name());
    }

    @PutMapping("/users/{id}/role")
    public UserDto changeRole(@PathVariable Long id,
                              @RequestBody Map<String, String> body,
                              @AuthenticationPrincipal AppUserDetails principal) {
        AppUser.Role role = parseRole(body == null ? null : body.get("role"), null);
        AppUser u = userService.changeRole(id, role, principal.getId());
        return new UserDto(u.getId(), u.getUsername(), u.getRole().name());
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails principal) {
        userService.delete(id, principal.getId());
    }

    @PutMapping("/players/{playerId}/owner")
    public Player assignOwner(@PathVariable Long playerId, @RequestBody Map<String, Long> body) {
        return userService.assignOwner(playerId, body == null ? null : body.get("userId"));
    }

    private AppUser.Role parseRole(String rawRole, AppUser.Role defaultRole) {
        if (rawRole == null || rawRole.isBlank()) {
            if (defaultRole != null) return defaultRole;
            throw new ValidationException("role обязательна");
        }
        try {
            return AppUser.Role.valueOf(rawRole.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Неизвестная роль: " + rawRole + " (допустимо: USER, ADMIN)");
        }
    }

    public record UserDto(Long id, String username, String role) {}
}
