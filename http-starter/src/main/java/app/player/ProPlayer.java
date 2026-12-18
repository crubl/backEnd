package app.player;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Pro")
public class ProPlayer extends Player {
    public ProPlayer() {}
    public ProPlayer(String name) { super(name); }

    @Override public int maxActiveTourments() { return 5; }
    @Override public String type() { return "Pro"; }
}