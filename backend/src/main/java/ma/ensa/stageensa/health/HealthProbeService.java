package ma.ensa.stageensa.health;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Service de vérification technique Phase 0 / 0.1 :
 * métadonnées JDBC, CRUD JPA, validation/rollback de transaction et tâche planifiée.
 */
@Service
public class HealthProbeService {

    private final HealthProbeRepository repository;
    private final DataSource dataSource;
    private final TransactionTemplate transactionTemplate;
    private final AtomicLong scheduledTicks = new AtomicLong(0);

    public HealthProbeService(
            HealthProbeRepository repository,
            DataSource dataSource,
            PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.dataSource = dataSource;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional
    public long recordProbe(String status) {
        repository.save(new HealthProbeEntity(status, Instant.now()));
        return repository.count();
    }

    @Transactional(readOnly = true)
    public long countProbes() {
        return repository.count();
    }

    public Map<String, Object> inspectDatabase() {
        Map<String, Object> info = new LinkedHashMap<>();
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            info.put("databaseProductName", meta.getDatabaseProductName());
            info.put("databaseProductVersion", meta.getDatabaseProductVersion());
            info.put("driverName", meta.getDriverName());
            info.put("driverVersion", meta.getDriverVersion());
            info.put("catalog", conn.getCatalog());
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1");
                 ResultSet rs = ps.executeQuery()) {
                info.put("jdbcPingOk", rs.next() && rs.getInt(1) == 1);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Échec de connexion JDBC : " + ex.getMessage(), ex);
        }
        return info;
    }

    /**
     * Exécute un cycle complet CRUD JPA (commit) puis un test de rollback explicite,
     * en nettoyant les données temporaires créées.
     */
    public Map<String, Object> verifyCrudAndRollback() {
        String markerCreate = "PHASE01_CRUD_TEST";
        String markerUpdated = "PHASE01_CRUD_UPDATED";
        String markerRollback = "PHASE01_ROLLBACK_TEST";

        Long createdId = transactionTemplate.execute(status -> {
            HealthProbeEntity saved = repository.save(new HealthProbeEntity(markerCreate, Instant.now()));
            return saved.getId();
        });

        boolean readOk = Boolean.TRUE.equals(transactionTemplate.execute(status ->
            repository.findById(createdId)
                .map(e -> markerCreate.equals(e.getStatus()))
                .orElse(false)
        ));

        boolean updateOk = Boolean.TRUE.equals(transactionTemplate.execute(status -> {
            HealthProbeEntity found = repository.findById(createdId).orElseThrow();
            found.setStatus(markerUpdated);
            repository.save(found);
            return markerUpdated.equals(repository.findById(createdId).orElseThrow().getStatus());
        }));

        boolean deleteOk = Boolean.TRUE.equals(transactionTemplate.execute(status -> {
            repository.deleteById(createdId);
            return repository.findById(createdId).isEmpty();
        }));

        long countBeforeRollback = countProbes();
        try {
            transactionTemplate.executeWithoutResult(status -> {
                repository.save(new HealthProbeEntity(markerRollback, Instant.now()));
                throw new IllegalStateException("Rollback volontaire de vérification Phase 0.1");
            });
        } catch (IllegalStateException expected) {
            // Rollback attendu
        }
        long countAfterRollback = countProbes();
        boolean rollbackOk = (countBeforeRollback == countAfterRollback);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("createOk", createdId != null);
        result.put("readOk", readOk);
        result.put("updateOk", updateOk);
        result.put("deleteOk", deleteOk);
        result.put("rollbackOk", rollbackOk);
        result.put("countBeforeRollback", countBeforeRollback);
        result.put("countAfterRollback", countAfterRollback);
        return result;
    }

    @Scheduled(fixedDelay = 30000)
    public void tick() {
        scheduledTicks.incrementAndGet();
    }

    public long getScheduledTicks() {
        return scheduledTicks.get();
    }
}
