package app.player;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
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

    // ВОЗВРАЩАЕМ List<PlayerDto> вместо List<Player>
    @GetMapping
    public List<PlayerDataTransObj> getAll(@RequestParam(required = false) String type) {
        return service.getAll(type);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Player create(@Valid @RequestBody CreatePlayerRequest req) {
        return service.create(req.name(), req.type());
    }

    @GetMapping("/{id}")
    public Player getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Player update(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return service.update(id, body.get("name"));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/exp")
    public Player addExp(@PathVariable Long id, @Valid @RequestBody AddExpRequest req) {
        return service.addExp(id, req.amount());
    }
}