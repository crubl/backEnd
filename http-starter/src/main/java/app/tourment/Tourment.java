package app.tourment;

import app.exception.ConflictException;
import app.exception.ValidationException;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tournaments")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type", discriminatorType = DiscriminatorType.STRING)
public abstract class Tourment {
    public static final int MAX_NAME_LENGTH = 255;

    public enum Status { Open, Going, Finished }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int gameId;
    private String name;
    private int minExp;
    private int minPlayers;
    private int duration;

    @Enumerated(EnumType.STRING)
    private Status status;

    @Version
    private Long version;

    @OneToMany(mappedBy = "tournament", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Registration> registrations = new ArrayList<>();

    protected Tourment() {}

    protected Tourment(int gameId, String name, int minExp, int minPlayers, int duration) {
        this.gameId = gameId;
        this.name = name;
        this.minExp = minExp;
        this.minPlayers = minPlayers;
        this.duration = duration;
        this.status = Status.Open;
    }

    public Long getId() { return id; }
    public int getGameId() { return gameId; }
    public String getName() { return name; }
    public int getMinExp() { return minExp; }
    public int getMinPlayers() { return minPlayers; }
    public int getDuration() { return duration; }
    public Status getStatus() { return status; }

    public void setName(String name) {
        if (name == null || name.isBlank()) throw new ValidationException("Название турнира не может быть пустым");
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Название турнира не должно превышать " + MAX_NAME_LENGTH + " символов");
        }
        this.name = name;
    }

    public void changeStatus(int registeredCount) {
        if (status == Status.Open) {
            if (registeredCount < minPlayers) throw new ConflictException("Недостаточно участников: нужно " + minPlayers);
            this.status = Status.Going;
        } else if (status == Status.Going) {
            this.status = Status.Finished;
        } else {
            throw new ConflictException("Турнир уже закончился");
        }
    }

    @JsonProperty("type")
    public abstract String type();
}