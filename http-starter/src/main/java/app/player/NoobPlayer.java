package app.player;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Noob")
public class NoobPlayer extends Player {
    public NoobPlayer() {}
    public NoobPlayer(String name) { super(name); }

    @Override public int maxActiveTourments() { return 2; }
    @Override public String type() { return "Noob"; }
}