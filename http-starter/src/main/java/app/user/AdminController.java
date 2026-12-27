package app.user;

import app.player.Player;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
        AppUser.Role role = req.role() == null ? AppUser.Role.USER : AppUser.Role.valueOf(req.role().toUpperCase());
        AppUser u = userService.create(req.username(), req.password(), role);
        return new UserDto(u.getId(), u.getUsername(), u.getRole().name());
    }

    @PutMapping("/users/{id}/role")
    public UserDto changeRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        AppUser.Role role = AppUser.Role.valueOf(body.get("role").toUpperCase());
        AppUser u = userService.changeRole(id, role);
        return new UserDto(u.getId(), u.getUsername(), u.getRole().name());
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id) {
        userService.delete(id);
    }

    @PutMapping("/players/{playerId}/owner")
    public Player assignOwner(@PathVariable Long playerId, @RequestBody Map<String, Long> body) {
        return userService.assignOwner(playerId, body.get("userId"));
    }

    public record UserDto(Long id, String username, String role) {}
}
