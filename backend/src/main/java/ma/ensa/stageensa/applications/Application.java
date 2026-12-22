package ma.ensa.stageensa.applications;

import jakarta.persistence.*;
import java.time.Instant;
import ma.ensa.stageensa.common.ConflictException;
import ma.ensa.stageensa.offers.InternshipType;
import ma.ensa.stageensa.offers.Offer;
import ma.ensa.stageensa.accounts.InscriptionUniversitaire;

@Entity
@Table(name = "candidature", uniqueConstraints = @UniqueConstraint(columnNames = {"etudiant_id", "offre_id"}))
public class Application {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inscription_id", nullable = false)
    private InscriptionUniversitaire enrollment;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offre_id", nullable = false)
    private Offer offer;
    @Column(nullable = false)
    private Long etudiantId;
    @Column(nullable = false)
    private Long anneeUniversitaireId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InternshipType typeOffre;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus statut = ApplicationStatus.SOUMISE;
    @Column(nullable = false, length = 255)
    private String cvPath;
    @Column(nullable = false, length = 150)
    private String cvNom;
    @Column(nullable = false, length = 255)
    private String lettrePath;
    @Column(nullable = false, length = 150)
    private String lettreNom;
    @Column(length = 2000)
    private String message;
    @Column(length = 500)
    private String motifRefus;
    private Instant acceptedAt;
    private Instant confirmationDeadline;
    private Instant confirmedAt;
    private Instant createdAt;
    private Instant updatedAt;

    protected Application() {}

    Application(InscriptionUniversitaire enrollment, Offer offer, Document cv, Document letter,
            String message, Instant now) {
        this.enrollment = enrollment;
        this.offer = offer;
        etudiantId = enrollment.getEtudiant().getId();
        anneeUniversitaireId = enrollment.getAnneeUniversitaire().getId();
        typeOffre = offer.getTypeOffre();
        cvPath = cv.path();
        cvNom = cv.name();
        lettrePath = letter.path();
        lettreNom = letter.name();
        this.message = message;
        createdAt = now;
        updatedAt = now;
    }

    record Document(String path, String name) {}

    void review(Instant now) {
        require(ApplicationStatus.SOUMISE);
        moveTo(ApplicationStatus.EN_EXAMEN, now);
    }

    void interview(Instant now) {
        require(ApplicationStatus.EN_EXAMEN);
        moveTo(ApplicationStatus.ENTRETIEN, now);
    }

    void accept(Instant now, Instant deadline) {
        require(ApplicationStatus.ENTRETIEN);
        acceptedAt = now;
        confirmationDeadline = deadline;
        moveTo(ApplicationStatus.ACCEPTEE, now);
    }

    void reject(String reason, Instant now) {
        require(ApplicationStatus.ENTRETIEN);
        motifRefus = reason;
        moveTo(ApplicationStatus.REFUSEE, now);
    }

    void withdraw(Instant now) {
        if (!ApplicationStatus.ACTIVE.contains(statut)) throw invalidTransition();
        moveTo(ApplicationStatus.RETIREE, now);
    }

    void confirm(Instant now) {
        require(ApplicationStatus.ACCEPTEE);
        if (isExpired(now)) {
            throw new ConflictException("APPLICATION_DEADLINE", "L’échéance de confirmation est dépassée.");
        }
        confirmedAt = now;
        moveTo(ApplicationStatus.CONFIRMEE, now);
    }

    void cancel(Instant now) {
        require(ApplicationStatus.ACCEPTEE);
        moveTo(ApplicationStatus.ANNULEE, now);
    }

    boolean expire(Instant now) {
        if (!isExpired(now)) return false;
        moveTo(ApplicationStatus.EXPIREE, now);
        return true;
    }

    boolean isExpired(Instant now) {
        return statut == ApplicationStatus.ACCEPTEE && !now.isBefore(confirmationDeadline);
    }

    void require(ApplicationStatus expected) {
        if (statut != expected) throw invalidTransition();
    }

    private static ConflictException invalidTransition() {
        return new ConflictException("APPLICATION_TRANSITION", "L’état de la candidature ne permet pas cette opération.");
    }

    private void moveTo(ApplicationStatus target, Instant now) {
        statut = target;
        updatedAt = now;
    }

    public Long getId() { return id; }
    public Offer getOffer() { return offer; }
    public InscriptionUniversitaire getEnrollment() { return enrollment; }
    Long getEtudiantId() { return etudiantId; }
    Long getAnneeUniversitaireId() { return anneeUniversitaireId; }
    InternshipType getTypeOffre() { return typeOffre; }
    ApplicationStatus getStatut() { return statut; }
    String getCvPath() { return cvPath; }
    String getCvNom() { return cvNom; }
    String getLettrePath() { return lettrePath; }
    String getLettreNom() { return lettreNom; }
    String getMessage() { return message; }
    String getMotifRefus() { return motifRefus; }
    Instant getAcceptedAt() { return acceptedAt; }
    Instant getConfirmationDeadline() { return confirmationDeadline; }
    Instant getConfirmedAt() { return confirmedAt; }
    Instant getCreatedAt() { return createdAt; }
}
