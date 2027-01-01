package app.repository;

import app.player.NoobPlayer;
import app.player.Player;
import app.user.AppUser;
import app.tourment.NoobTourment;
import app.tourment.Registration;
import app.tourment.Tourment;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PlayerRepositoryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:18");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired private PlayerRepository playerRepo;
    @Autowired private TourmentRepository tourmentRepo;
    @Autowired private RegistrationRepository regRepo;
    @Autowired private UserRepository userRepo;

    @Autowired private EntityManager entityManager;

    @Test
    void saveRegistration_withRelations_persistsCorrectly() {
        AppUser owner = userRepo.save(new AppUser("alice", "hash", AppUser.Role.USER));
        NoobPlayer playerEntity = new NoobPlayer("Ivan");
        playerEntity.setOwner(owner);
        Player p = playerRepo.save(playerEntity);
        Tourment t = tourmentRepo.save(new NoobTourment(1, "Cup", 0, 1, 60));

        Registration reg = regRepo.save(new Registration(p, t));

        entityManager.flush();
        entityManager.clear();

        assertThat(reg.getId()).isNotNull();

        Player loadedPlayer = playerRepo.findAllWithRegistrations().get(0);

        assertThat(loadedPlayer.getRegistrations()).hasSize(1);
        assertThat(loadedPlayer.getRegistrations().get(0).getTournament().getName()).isEqualTo("Cup");
    }
}