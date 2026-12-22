package ma.ensa.stageensa.conventions;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import ma.ensa.stageensa.accounts.Role;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class AvenantService {
    public record Input(@NotBlank @Size(max = 180) String objet, @NotBlank @Size(max = 500) String motif,
            @NotNull @Valid ConventionDtos.Details modifications) {}
    public record View(Long id, int numero, Long auteurId, String objet, String motif, ConventionDtos.Details modifications,
            String statut, String motifRefus, Instant createdAt, Instant decidedAt) {}

    private final ConventionAccess access;
    private final AvenantRepository amendments;
    private final ConventionService conventions;
    private final AuditService audit;
    private final ClockProvider clock;
    private final JdbcTemplate jdbc;

    AvenantService(ConventionAccess access, AvenantRepository amendments, ConventionService conventions,
            AuditService audit, ClockProvider clock, JdbcTemplate jdbc) {
        this.access = access;
        this.amendments = amendments;
        this.conventions = conventions;
        this.audit = audit;
        this.clock = clock;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<View> list(Long conventionId, CustomUserDetails user) {
        access.read(conventionId, user);
        return amendments.findByConventionIdOrderByNumeroAvenantDesc(conventionId).stream()
                .filter(a -> a.statut != Avenant.Status.BROUILLON || user.getRole() == Role.ENTREPRISE)
                .map(AvenantService::view).toList();
    }

    public View create(Long id, CustomUserDetails user, Input request) {
        var convention = access.lock(id, user, Role.ENTREPRISE);
        convention.require(ConventionStatus.SIGNEE);
        assertNotEvaluated(id);
        var details = request.modifications();
        validateAmendment(convention, details);
        var a = new Avenant();
        a.conventionId = id;
        a.numeroAvenant = amendments.findFirstByConventionIdOrderByNumeroAvenantDesc(id)
                .map(last -> last.numeroAvenant + 1).orElse(1);
        a.auteurId = user.getCompteId();
        a.objet = request.objet().strip();
        a.motif = request.motif().strip();
        a.sujet = details.sujet().strip();
        a.missions = details.missions().strip();
        a.dateDebut = details.dateDebut();
        a.dateFin = details.dateFin();
        a.gratificationPrevue = details.gratificationPrevue();
        a.montantMensuel = details.montantMensuel();
        a.createdAt = clock.now();
        return view(amendments.save(a));
    }

    public View submit(Long id, Long amendmentId, CustomUserDetails user) {
        var c = access.lock(id, user, Role.ENTREPRISE);
        c.require(ConventionStatus.SIGNEE);
        assertNotEvaluated(id);
        var a = find(id, amendmentId);
        expect(a, Avenant.Status.BROUILLON);
        if (amendments.existsByConventionIdAndStatut(id, Avenant.Status.A_VALIDER)) {
            throw new ConflictException("AVENANT_PENDING", "Un avenant est déjà en attente de décision.");
        }
        a.statut = Avenant.Status.A_VALIDER;
        return view(a);
    }

    public View decide(Long id, Long amendmentId, CustomUserDetails user, String rejection) {
        var c = access.lock(id, user, Role.COORDINATEUR);
        c.require(ConventionStatus.SIGNEE);
        var a = find(id, amendmentId);
        expect(a, Avenant.Status.A_VALIDER);
        if (rejection == null) {
            assertNotEvaluated(id);
            validateAmendment(c, a.details());
            if (c.getApplication().getOffer().getTypeOffre() == ma.ensa.stageensa.offers.InternshipType.PFE) {
                var planned = jdbc.query("select date_heure_debut from soutenance where convention_id=?",
                        (rs, row) -> rs.getTimestamp(1).toInstant(), id).stream().findFirst();
                if (planned.isPresent() && !a.details().dateFin().isBefore(java.time.LocalDate.ofInstant(
                        planned.get(), ma.ensa.stageensa.offers.OfferService.MOROCCO))) {
                    throw new ConflictException("AVENANT_SOUTENANCE", "La fin du stage doit précéder la soutenance planifiée.");
                }
            }
        }
        a.statut = rejection == null ? Avenant.Status.APPROUVEE : Avenant.Status.REFUSEE;
        a.motifRefus = rejection;
        a.decidedAt = clock.now();
        String event = rejection == null ? "AVENANT_APPROUVE" : "AVENANT_REFUSE";
        audit.record("AVENANT", a.id, event, rejection, user.getCompteId());
        var application = c.getApplication();
        for (var account : List.of(application.getEnrollment().getEtudiant().getCompte(),
                application.getOffer().getEntreprise().getCompte(), c.getEncadrant().getCompte())) {
            conventions.notify(account, event, "Décision sur un avenant",
                    rejection == null ? "Les nouvelles conditions s’appliquent au stage." : "Motif : " + rejection,
                    event + "_" + amendmentId);
        }
        return view(a);
    }

    private void assertNotEvaluated(Long conventionId) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM evaluation_tuteur WHERE convention_id = ?", Long.class, conventionId) > 0) {
            throw new ConflictException("AVENANT_STAGE_EVALUE", "Le dossier d’un stage déjà évalué est figé.");
        }
    }

    private static void validateAmendment(DraftConvention c, ConventionDtos.Details details) {
        ConventionService.validateDetails(c, details);
        var signature = java.time.LocalDate.ofInstant(c.getSigneeLe(), ma.ensa.stageensa.offers.OfferService.MOROCCO);
        if (!signature.isBefore(details.dateDebut())) {
            throw new BadRequestException("AVENANT_DEBUT", "Le début du stage doit rester postérieur à l’enregistrement de la signature.");
        }
    }

    private Avenant find(Long conventionId, Long amendmentId) {
        return amendments.findByIdAndConventionId(amendmentId, conventionId)
                .orElseThrow(() -> new ResourceNotFoundException("AVENANT_ABSENT", "Avenant introuvable."));
    }

    private static void expect(Avenant amendment, Avenant.Status status) {
        if (amendment.statut != status) throw new ConflictException("AVENANT_TRANSITION", "L’état de l’avenant ne permet pas cette opération.");
    }

    private static View view(Avenant a) {
        return new View(a.id, a.numeroAvenant, a.auteurId, a.objet, a.motif, a.details(), a.statut.name(),
                a.motifRefus, a.createdAt, a.decidedAt);
    }
}
