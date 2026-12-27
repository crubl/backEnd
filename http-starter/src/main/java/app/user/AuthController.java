package app.user;

import app.security.AppUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record RegisterRequest(
            @NotBlank(message = "username не должно быть пустым") String username,
            @NotBlank(message = "password не должно быть пустым") String password
    ) {}

    public record AuthResponse(Long id, String username, String role) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        AppUser user = authService.register(req.username(), req.password());
        return new AuthResponse(user.getId(), user.getUsername(), user.getRole().name());
    }

    @GetMapping("/login")
    public AuthResponse login(@AuthenticationPrincipal AppUserDetails principal) {
        return new AuthResponse(principal.getId(), principal.getUsername(), principal.getRole().name());
    }

    @GetMapping("/me")
    public AuthResponse me(@AuthenticationPrincipal AppUserDetails principal) {
        return new AuthResponse(principal.getId(), principal.getUsername(), principal.getRole().name());
    }
}
