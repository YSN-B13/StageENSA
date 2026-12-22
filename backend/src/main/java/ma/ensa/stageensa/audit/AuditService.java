package ma.ensa.stageensa.audit;

import ma.ensa.stageensa.accounts.CoordinateurRepository;
import ma.ensa.stageensa.common.ClockProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final HistoriqueValidationRepository repository;
    private final ClockProvider clockProvider;
    private final CoordinateurRepository coordinators;

    public AuditService(HistoriqueValidationRepository repository, ClockProvider clockProvider,
            CoordinateurRepository coordinators) {
        this.repository = repository;
        this.clockProvider = clockProvider;
        this.coordinators = coordinators;
    }

    @Transactional
    public void record(String entiteType, Long entiteId, String decision, String motif, Long auteurCompteId) {
        repository.save(new HistoriqueValidation(
                entiteType, entiteId, decision, motif, auteurCompteId, clockProvider.now()));
    }

    @Transactional(readOnly = true)
    public Page<HistoriqueValidation> list(Long actorId, String entiteType, String decision, Pageable pageable) {
        Long track = coordinators.findByCompteId(actorId).map(c -> c.getFiliere().getId()).orElse(null);
        return repository.findVisible(actorId, track, entiteType, decision, pageable);
    }
}
