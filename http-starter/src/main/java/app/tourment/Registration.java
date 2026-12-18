package app.tourment;

import app.player.Player;
import jakarta.persistence.*;

@Entity
@Table(name = "registrations")
public class Registration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tourment tournament;

    protected Registration() {}

    public Registration(Player player, Tourment tournament) {
        this.player = player;
        this.tournament = tournament;
    }

    public Long getId() { return id; }
    public Player getPlayer() { return player; }
    public Tourment getTournament() { return tournament; }
}