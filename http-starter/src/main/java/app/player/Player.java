package app.player;

import app.exception.ValidationException;
import app.tourment.Registration;
import app.user.AppUser;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "players")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type", discriminatorType = DiscriminatorType.STRING)
public abstract class Player {
    public static final int MAX_NAME_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private long exp;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private AppUser owner;

    @OneToMany(mappedBy = "player", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Registration> registrations = new ArrayList<>();

    protected Player() {}

    protected Player(String name) {
        setName(name);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public long getExp() { return exp; }
    public AppUser getOwner() { return owner; }
    public List<Registration> getRegistrations() { return registrations; }

    public void setOwner(AppUser owner) { this.owner = owner; }

    public void setName(String name) {
        if (name == null || name.isBlank()) throw new ValidationException("Имя игрока не может быть пустым");
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Имя игрока не должно превышать " + MAX_NAME_LENGTH + " символов");
        }
        this.name = name;
    }

    public void addExp(long time) {
        if (time < 0) throw new ValidationException("Опыт не может быть отрицательным");
        try {
            this.exp = Math.addExact(this.exp, time);
        } catch (ArithmeticException e) {
            throw new ValidationException("Переполнение опыта игрока");
        }
    }

    public abstract int maxActiveTourments();

    @JsonProperty("type")
    public abstract String type();
}