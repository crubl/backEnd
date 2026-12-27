package app.tourment;

import app.exception.ForbiddenException;
import app.security.AppUserDetails;
import app.user.AppUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/registrations")
public class RegistrationController {
    private final RegistrationService service;

    public RegistrationController(RegistrationService service) {
        this.service = service;
    }

    public record RegisterRequest(
            @Positive(message = "tournamentId должен быть положительным") Long tournamentId,
            @Positive(message = "playerId должен быть положительным") Long playerId) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Registration register(@Valid @RequestBody RegisterRequest req,
                                 @AuthenticationPrincipal AppUserDetails principal) {
        return service.register(req.tournamentId(), req.playerId(), principal.getRole(), principal.getId());
    }

    @GetMapping
    public List<Registration> getAll(@AuthenticationPrincipal AppUserDetails principal) {
        return service.getAll(principal.getRole(), principal.getId());
    }
}
