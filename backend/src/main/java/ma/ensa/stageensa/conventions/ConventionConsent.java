package ma.ensa.stageensa.conventions;

import jakarta.persistence.*;
import java.time.Instant;
import ma.ensa.stageensa.accounts.Compte;
import ma.ensa.stageensa.accounts.Role;

@Entity
@Table(name = "convention_approbation", uniqueConstraints = @UniqueConstraint(columnNames = {"version_id", "role"}))
class ConventionConsent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, updatable = false)
    private Long versionId;
    @Column(nullable = false, updatable = false)
    private Long signataireId;
    @Column(nullable = false, updatable = false, length = 250)
    private String identite;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private Role role;
    @Column(nullable = false, updatable = false)
    private boolean consentement;
    @Column(nullable = false, updatable = false)
    private Instant signeeLe;

    protected ConventionConsent() {}

    ConventionConsent(Long versionId, Compte account, Instant now) {
        this.versionId = versionId;
        signataireId = account.getId();
        identite = account.getPrenom() + " " + account.getNom();
        role = account.getRole();
        consentement = true;
        signeeLe = now;
    }

    ConventionApprovalService.Proof proof() {
        return new ConventionApprovalService.Proof(signataireId, identite, role, consentement, signeeLe);
    }
}
