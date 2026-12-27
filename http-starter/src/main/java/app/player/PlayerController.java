package app.player;

import app.security.AppUserDetails;
import app.user.AppUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/players")
public class PlayerController {
    private final PlayerService service;

    public PlayerController(PlayerService service) {
        this.service = service;
    }

    public record CreatePlayerRequest(
            @NotBlank(message = "name не должно быть пустым") String name,
            @NotBlank(message = "type не должно быть пустым") String type) {}

    public record AddExpRequest(
            @NotNull(message = "amount обязательно") BigDecimal amount) {}

    @GetMapping
    public List<PlayerDataTransObj> getAll(@RequestParam(required = false) String type,
                                           @AuthenticationPrincipal AppUserDetails principal) {
        return service.getAll(type, principal.getRole(), principal.getId());
    }

    @GetMapping("/me")
    public PlayerDataTransObj getMe(@AuthenticationPrincipal AppUserDetails principal) {
        Player player = service.getByOwnerUserId(principal.getId());
        return service.getByIdDto(player.getId(), principal.getRole(), principal.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Player create(@Valid @RequestBody CreatePlayerRequest req,
                         @AuthenticationPrincipal AppUserDetails principal) {
        return service.create(req.name(), req.type(), principal.getId());
    }

    @GetMapping("/{id}")
    public PlayerDataTransObj getById(@PathVariable Long id,
                                      @AuthenticationPrincipal AppUserDetails principal) {
        return service.getByIdDto(id, principal.getRole(), principal.getId());
    }

    @PutMapping("/{id}")
    public Player update(@PathVariable Long id, @RequestBody Map<String, String> body,
                         @AuthenticationPrincipal AppUserDetails principal) {
        return service.update(id, body.get("name"), principal.getRole(), principal.getId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails principal) {
        service.delete(id, principal.getRole(), principal.getId());
    }

    @PostMapping("/{id}/exp")
    public Player addExp(@PathVariable Long id, @Valid @RequestBody AddExpRequest req,
                         @AuthenticationPrincipal AppUserDetails principal) {
        return service.addExp(id, req.amount(), principal.getRole(), principal.getId());
    }
}
