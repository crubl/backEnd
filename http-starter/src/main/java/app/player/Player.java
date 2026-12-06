package app.player;

import app.exception.ValidationException;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.concurrent.atomic.AtomicLong;

public abstract class Player {
    private final int id;
    private String name;
    private final AtomicLong exp = new AtomicLong(0);

    protected Player(int id, String name) {
        this.id = id;
        if (name == null || name.isBlank()) {
            throw new ValidationException("Имя игрока не может быть пустым");
        }
        this.name = name;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public long getExp() { return exp.get(); }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Имя игрока не может быть пустым");
        }
        this.name = name;
    }

    public void addExp(long time) {
        if (time < 0) {
            throw new ValidationException("Опыт не может быть отрицательным");
        }
        try {
            exp.updateAndGet(current -> Math.addExact(current, time));
        } catch (ArithmeticException e) {
            throw new ValidationException("Переполнение опыта игрока");
        }
    }

    public abstract int maxActiveTourments();

    @JsonProperty("type")
    public abstract String type();
}