package ma.ensa.stageensa.conventions;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.Objects;
import ma.ensa.stageensa.parameters.GradeThresholds;
import java.time.Instant;
import java.time.LocalDate;
import ma.ensa.stageensa.applications.Application;
import ma.ensa.stageensa.accounts.Enseignant;
import ma.ensa.stageensa.common.ConflictException;

@Entity
@Table(name = "convention")
public class DraftConvention {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidature_id", nullable = false, unique = true)
    private Application application;
    @Column(nullable = false)
    private LocalDate dateDebut;
    @Column(nullable = false)
    private LocalDate dateFin;
    @Column(nullable = false, length = 20) @Enumerated(EnumType.STRING)
    private ConventionStatus statut = ConventionStatus.BROUILLON;
    @Column(nullable = false)
    private Instant createdAt;
    @Column(unique = true, length = 30)
    String numero;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "tuteur_id")
    Tuteur tuteur;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "encadrant_id")
    Enseignant encadrant;
    @Column(length = 255)
    String sujet;
    @Column(columnDefinition = "text")
    String missions;
    @Column(nullable = false)
    boolean gratificationPrevue;
    @Column(precision = 10, scale = 2)
    BigDecimal montantMensuel;
    @Column(length = 500)
    String motifDecision;
    @Lob
    byte[] pdfValide;
    Instant valideeLe;
    Instant signeeLe;
    Integer periodiciteRapports;
    Integer delaiRapports;
    @Column(precision = 5, scale = 2)
    BigDecimal seuilAdmission;
    @Column(precision = 5, scale = 2)
    BigDecimal seuilAssezBien;
    @Column(precision = 5, scale = 2)
    BigDecimal seuilBien;
    @Column(precision = 5, scale = 2)
    BigDecimal seuilTresBien;

    protected DraftConvention() {}

    public DraftConvention(Application application, Instant now) {
        this.application = application;
        dateDebut = application.getOffer().getDateDebut();
        dateFin = application.getOffer().getDateFin();
        createdAt = now;
    }

    public Long getId() { return id; }
    public Application getApplication() { return application; }
    public ConventionStatus getStatut() { return statut; }
    public Tuteur getTuteur() { return tuteur; }
    public Enseignant getEncadrant() { return encadrant; }
    public Integer getPeriodiciteRapports() { return periodiciteRapports; }
    public Integer getDelaiRapports() { return delaiRapports; }
    public BigDecimal getSeuilAdmission() { return seuilAdmission; }
    public GradeThresholds getGradeThresholds() {
        var defaults = GradeThresholds.DEFAULTS;
        return new GradeThresholds(
                Objects.requireNonNullElse(seuilAdmission, defaults.admission()),
                Objects.requireNonNullElse(seuilAssezBien, defaults.assezBien()),
                Objects.requireNonNullElse(seuilBien, defaults.bien()),
                Objects.requireNonNullElse(seuilTresBien, defaults.tresBien()));
    }
    Instant getSigneeLe() { return signeeLe; }

    public ConventionDtos.Details original() {
        return new ConventionDtos.Details(sujet, missions, dateDebut, dateFin, gratificationPrevue, montantMensuel);
    }

    void edit(ConventionDtos.Details data, Tuteur tutor) {
        require(ConventionStatus.BROUILLON);
        sujet = data.sujet().strip();
        missions = data.missions().strip();
        dateDebut = data.dateDebut();
        dateFin = data.dateFin();
        gratificationPrevue = data.gratificationPrevue();
        montantMensuel = data.montantMensuel();
        tuteur = tutor;
    }

    void transition(ConventionStatus from, ConventionStatus to, String motif) {
        require(from);
        statut = to;
        motifDecision = motif;
    }

    public void require(ConventionStatus expected) {
        if (statut != expected) {
            throw new ConflictException("CONVENTION_TRANSITION", "L’état de la convention ne permet pas cette opération.");
        }
    }

    void cancel(String reason) {
        if (statut == ConventionStatus.SIGNEE || statut == ConventionStatus.ANNULEE) {
            throw new ConflictException("CONVENTION_CANCEL", "Une convention signée ou déjà annulée ne peut pas être annulée.");
        }
        statut = ConventionStatus.ANNULEE;
        motifDecision = reason;
    }
}
