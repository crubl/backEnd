package app.tourment;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Noob")
public class NoobTourment extends Tourment {
    public NoobTourment() {}
    public NoobTourment(int gameId, String name, int minExp, int minPlayers, int duration) {
        super(gameId, name, minExp, minPlayers, duration);
    }
    @Override public String type() { return "Noob"; }
}