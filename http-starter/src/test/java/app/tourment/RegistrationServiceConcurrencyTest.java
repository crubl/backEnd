package app.tourment;

import app.LockRegistry;
import app.Storage;
import app.exception.ConflictException;
import app.player.Player;
import app.player.PlayerService;
import app.repository.PlayerRepository;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RegistrationServiceConcurrencyTest {

    private Storage store;
    private PlayerService playerService;
    private TourmentService tourmentService;
    private RegistrationService service;

    @BeforeEach
    void setUp() {
        store = new Storage();
        PlayerRepository playerRepo = new PlayerRepository(store);
        TourmentRepository tourmentRepo = new TourmentRepository(store);
        RegistrationRepository registrationRepo = new RegistrationRepository(store);
        LockRegistry locks = new LockRegistry();

        playerService = new PlayerService(playerRepo, registrationRepo, locks);
        tourmentService = new TourmentService(tourmentRepo, registrationRepo, locks);
        service = new RegistrationService(registrationRepo, playerService, tourmentService, locks);
    }

    @Test
    void register_concurrentSamePlayer_createsOnlyOneRegistration() throws Exception {
        Player p = playerService.create("Ivan", "NOOB");
        Tourment t = tourmentService.create("NOOB", "Cup", 1, 0, 1, 7);

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger conflicts = new AtomicInteger();
        AtomicInteger successes = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    service.register(t.getId(), p.getId());
                    successes.incrementAndGet();
                } catch (ConflictException e) {
                    conflicts.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();
        done.await(5, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertThat(successes.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(threads - 1);
        assertThat(store.registrations).hasSize(1);
    }
}