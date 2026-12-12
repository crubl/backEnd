package app.tourment;

import app.exception.ConflictException;
import app.exception.ValidationException;
import com.fasterxml.jackson.annotation.JsonProperty;

public abstract class Tourment {
    public enum Status { Open, Going, Finished }

    private final int id;
    private final int gameId;
    private final int minExp;
    private final int minPlayers;
    private final int duration;
    private Status status;
    private String name;

    protected Tourment(int id, int gameId, String name, int minExp, int minPlayers, int duration) {
        if (minPlayers < 0) throw new ValidationException("minPlayers не может быть отрицательным");
        if (duration < 0) throw new ValidationException("duration не может быть отрицательным");

        this.id = id;
        this.gameId = gameId;
        this.minExp = minExp;
        this.minPlayers = minPlayers;
        this.name = name;
        this.duration = duration;
        this.status = Status.Open;
    }

    public int getId() { return id; }
    public int getGameId() { return gameId; }
    public String getName() { return name; }
    public int getMinExp() { return minExp; }
    public int getMinPlayers() { return minPlayers; }
    public int getDuration() { return duration; }
    public Status getStatus() { return status; }

    public void setName(String name) {
        if (name == null || name.isBlank()) throw new ValidationException("название турнира не может быть пустым");
        this.name = name;
    }

    public void changeStatus(int registeredCount) {
        if (status == Status.Open) {
            if (registeredCount < minPlayers) {
                throw new ConflictException("Недостаточно участников для старта: требуется " + minPlayers + ", зарегистрировано " + registeredCount);
            }
            this.status = Status.Going;
        } else if (status == Status.Going) {
            this.status = Status.Finished;
        } else {
            throw new ConflictException("Турнир уже закончился и возобновить его нельзя");
        }
    }

    @JsonProperty("type")
    public abstract String type();
}