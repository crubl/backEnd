package app.tourment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tournaments")
public class TourmentController {
    private final TourmentService service;

    public TourmentController(TourmentService service) {
        this.service = service;
    }

    public record CreateTourmentRequest(
            @NotBlank(message = "type не должно быть пустым") String type,
            @NotBlank(message = "name не должно быть пустым") String name,
            Integer gameId, Integer minExp, Integer minPlayers, Integer duration) {}

    @GetMapping
    public List<Tourment> getAll(@RequestParam(required = false) String type) {
        return service.getAll(type);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Tourment create(@Valid @RequestBody CreateTourmentRequest req) {
        int gameId = req.gameId() != null ? req.gameId() : 1;
        int minExp = req.minExp() != null ? req.minExp() : 0;
        int minPlayers = req.minPlayers() != null ? req.minPlayers() : 1;
        int duration = req.duration() != null ? req.duration() : 60;

        return service.create(req.type(), req.name(), gameId, minExp, minPlayers, duration);
    }

    @GetMapping("/{id}")
    public Tourment getById(@PathVariable int id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Tourment update(@PathVariable int id, @RequestBody Map<String, String> body) {
        return service.update(id, body.get("name"));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id) {
        service.delete(id);
    }

    @PostMapping("/{id}/status")
    public Tourment changeStatus(@PathVariable int id) {
        return service.changeStatus(id);
    }
}