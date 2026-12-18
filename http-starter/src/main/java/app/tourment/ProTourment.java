package app.tourment;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Pro")
public class ProTourment extends Tourment {
    public ProTourment() {}
    public ProTourment(int gameId, String name, int minExp, int minPlayers, int duration) {
        super(gameId, name, minExp, minPlayers, duration);
    }
    @Override public String type() { return "Pro"; }
}