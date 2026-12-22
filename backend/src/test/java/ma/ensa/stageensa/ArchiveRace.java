package ma.ensa.stageensa;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;

final class ArchiveRace {
    private ArchiveRace() {}

    static void archiveWhileJobRuns(JdbcTemplate jdbc, Long year, Runnable job) throws Exception {
        boolean waitedForYear = false;
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            java.util.concurrent.Future<?> worker;
            try (var archive = jdbc.getDataSource().getConnection();
                    var update = archive.prepareStatement(
                            "update annee_universitaire set cloturee=true, active=false where id=?");
                    var statement = archive.createStatement();
                    var session = statement.executeQuery("select connection_id()")) {
                session.next();
                long archiveId = session.getLong(1);
                archive.setAutoCommit(false);
                update.setLong(1, year);
                update.executeUpdate();
                worker = workers.submit(job);
                try {
                    long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
                    while (!worker.isDone() && System.nanoTime() < limit) {
                        int waits = jdbc.queryForObject("""
                            select count(*) from performance_schema.data_lock_waits w
                            join performance_schema.threads t on t.thread_id=w.blocking_thread_id
                            join performance_schema.data_locks l on l.engine_lock_id=w.requesting_engine_lock_id
                            where t.processlist_id=? and l.object_schema=database()
                              and l.object_name='annee_universitaire'
                            """, Integer.class, archiveId);
                        if (waits > 0) {
                            waitedForYear = true;
                            break;
                        }
                        Thread.sleep(25);
                    }
                    assertFalse(worker.isDone(), "Le job a terminé avant le commit d’archivage");
                } finally {
                    archive.commit();
                }
            }
            worker.get(15, TimeUnit.SECONDS);
        }
        assertTrue(waitedForYear, "MySQL doit observer le job en attente du verrou d’année");
    }
}
