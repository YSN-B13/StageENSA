package ma.ensa.stageensa.conventions;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ma.ensa.stageensa.accounts.CompteRepository;
import ma.ensa.stageensa.accounts.Role;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.common.ConflictException;
import ma.ensa.stageensa.common.ResourceNotFoundException;
import ma.ensa.stageensa.offers.OfferService;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class ConventionApprovalService {
    private final ConventionAccess access;
    private final ConventionService conventions;
    private final ConventionVersionRepository versions;
    private final ConventionConsentRepository consents;
    private final CompteRepository accounts;
    private final ConventionPdf pdf;
    private final ClockProvider clock;
    private final AuditService audit;

    ConventionApprovalService(ConventionAccess access, ConventionService conventions,
            ConventionVersionRepository versions, ConventionConsentRepository consents,
            CompteRepository accounts, ConventionPdf pdf, ClockProvider clock, AuditService audit) {
        this.access = access;
        this.conventions = conventions;
        this.versions = versions;
        this.consents = consents;
        this.accounts = accounts;
        this.pdf = pdf;
        this.clock = clock;
        this.audit = audit;
    }

    public record Input(@NotNull @Positive Integer version, @NotNull @Pattern(regexp = "[0-9a-f]{64}") String empreinte,
            @NotNull @AssertTrue Boolean consentement) {}
    public record Proof(Long compteId, String identite, Role role, boolean consentement, Instant signeeLe) {}
    public record Version(int numero, String empreinte, List<Proof> approbations, boolean finalDisponible) {}

    @Transactional(readOnly = true)
    public List<Version> list(Long id, CustomUserDetails actor) {
        access.read(id, actor);
        return versions.summaries(id).stream().map(v -> new Version(v.getVersionDocument(), v.getEmpreinte(),
                proofs(v.getId()), v.getFinalDisponible())).toList();
    }

    @Transactional(readOnly = true)
    public ConventionService.Download download(Long id, int revision, boolean finalized, CustomUserDetails actor) {
        var convention = access.read(id, actor);
        var version = versions.findByConventionIdAndVersionDocument(id, revision)
                .orElseThrow(ConventionApprovalService::missing);
        var bytes = finalized ? version.pdfFinal : version.pdfOriginal;
        if (bytes == null) throw missing();
        return new ConventionService.Download(new ByteArrayResource(bytes),
                convention.numero + "-v" + revision + (finalized ? "-approuvee" : "") + ".pdf");
    }

    public Version revise(Long id, CustomUserDetails actor) {
        var convention = access.lock(id, actor, Role.COORDINATEUR);
        convention.require(ConventionStatus.VALIDEE);
        ConventionPolicy.beforeStart(convention.original().dateDebut(), today());
        var latest = current(id);
        int revision = latest.versionDocument + 1;
        var bytes = pdf.generate(conventions.detail(id, actor), revision);
        var next = versions.save(new ConventionVersion(id, revision, bytes));
        convention.pdfValide = bytes;
        audit.record("CONVENTION", id, "CONVENTION_VERSION_PUBLIEE", "Version " + revision, actor.getCompteId());
        conventions.decision(convention, actor, "CONVENTION_NOUVELLE_VERSION",
                "La version " + revision + " de la convention " + convention.numero + " est disponible pour approbation.");
        return new Version(revision, next.empreinte, List.of(), false);
    }

    public Version approve(Long id, CustomUserDetails actor, Input input) {
        if (actor.getRole() == Role.ENSEIGNANT) throw ConventionAccess.forbidden();
        if (!Boolean.TRUE.equals(input.consentement())) {
            throw new BadRequestException("CONSENT_REQUIRED", "Confirmez explicitement votre consentement.");
        }
        var convention = access.lock(id, actor);
        convention.require(ConventionStatus.VALIDEE);
        ConventionPolicy.beforeStart(convention.original().dateDebut(), today());
        var version = current(id);
        if (version.versionDocument != input.version() || !version.empreinte.equals(input.empreinte())
                || !version.empreinte.equals(ConventionVersion.fingerprint(version.pdfOriginal))) {
            throw new ConflictException("CONVENTION_VERSION_CHANGED", "Consultez le PDF de la version en vigueur.");
        }
        var approvals = proofs(version.id);
        if (approvals.stream().anyMatch(proof -> proof.role() == actor.getRole())) {
            throw new ConflictException("CONVENTION_ALREADY_APPROVED", "Cette partie a déjà approuvé cette version.");
        }
        var account = accounts.findById(actor.getCompteId()).filter(a -> a.isActif() && a.getRole() == actor.getRole())
                .orElseThrow(ConventionAccess::forbidden);
        var now = clock.now();
        consents.save(new ConventionConsent(version.id, account, now));
        audit.record("CONVENTION", id, "CONVENTION_APPROUVEE", "Version " + version.versionDocument, actor.getCompteId());
        var updated = proofs(version.id);
        if (updated.size() == 3) {
            version.pdfFinal = pdf.approved(version.pdfOriginal, convention.numero, version.versionDocument,
                    version.empreinte, updated);
            conventions.finalizeApproval(convention, actor);
        }
        return new Version(version.versionDocument, version.empreinte, updated, version.pdfFinal != null);
    }

    private List<Proof> proofs(Long versionId) {
        return consents.findByVersionIdOrderById(versionId).stream().map(ConventionConsent::proof).toList();
    }

    private ConventionVersion current(Long id) {
        return versions.findFirstByConventionIdOrderByVersionDocumentDesc(id).orElseThrow(ConventionApprovalService::missing);
    }

    private LocalDate today() {
        return LocalDate.ofInstant(clock.now(), OfferService.MOROCCO);
    }

    private static ResourceNotFoundException missing() {
        return new ResourceNotFoundException("CONVENTION_VERSION_ABSENT", "Document de cette version indisponible.");
    }
}
