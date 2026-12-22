package ma.ensa.stageensa.offers;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import ma.ensa.stageensa.accounts.Entreprise;
import ma.ensa.stageensa.common.ConflictException;
import ma.ensa.stageensa.referentials.AnneeUniversitaire;
import ma.ensa.stageensa.referentials.Competence;
import ma.ensa.stageensa.referentials.Filiere;

@Entity
@Table(name = "offre")
public class Offer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_id", nullable = false)
    private Entreprise entreprise;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "annee_universitaire_id", nullable = false)
    private AnneeUniversitaire anneeUniversitaire;
    @Column(nullable = false, length = 180)
    private String titre;
    @Column(nullable = false, length = 6000)
    private String description;
    @Column(length = 4000)
    private String descriptionComplementaire;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InternshipType typeOffre;
    private int dureeMois;
    private Integer dureeMinAppliquee;
    private Integer dureeMaxAppliquee;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private LocalDate dateLimite;
    @Column(nullable = false, length = 120)
    private String lieu;
    @Column(nullable = false, length = 80)
    private String ville;
    private int nbPlaces;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OfferStatus statut = OfferStatus.BROUILLON;
    @Column(length = 500)
    private String motifRefus;
    private int revisionSoumission;
    private Instant createdAt;
    private Instant updatedAt;
    @ManyToMany
    @JoinTable(name = "offre_filiere", joinColumns = @JoinColumn(name = "offre_id"),
            inverseJoinColumns = @JoinColumn(name = "filiere_id"))
    private Set<Filiere> filieres = new HashSet<>();
    @ManyToMany
    @JoinTable(name = "offre_competence", joinColumns = @JoinColumn(name = "offre_id"),
            inverseJoinColumns = @JoinColumn(name = "competence_id"))
    private Set<Competence> competences = new HashSet<>();

    protected Offer() {}

    Offer(Entreprise entreprise, Instant now) {
        this.entreprise = entreprise;
        createdAt = now;
    }

    void editDraft(OfferDtos.Edit data, AnneeUniversitaire year, Set<Filiere> tracks, Set<Competence> skills,
            Instant now) {
        require(OfferStatus.BROUILLON);
        anneeUniversitaire = year;
        titre = data.titre().strip();
        description = data.description().strip();
        descriptionComplementaire = data.descriptionComplementaire();
        typeOffre = data.typeOffre();
        dureeMois = data.dureeMois();
        dateDebut = data.dateDebut();
        dateFin = data.dateFin();
        dateLimite = data.dateLimite();
        lieu = data.lieu().strip();
        ville = data.ville().strip();
        nbPlaces = data.nbPlaces();
        filieres.clear();
        filieres.addAll(tracks);
        competences.clear();
        competences.addAll(skills);
        updatedAt = now;
    }

    void editPublished(OfferDtos.Edit data, LocalDate today, Instant now) {
        require(OfferStatus.PUBLIEE);
        if (data.changesProtectedFields() || dateLimite.isBefore(today)) {
            throw new ConflictException("OFFER_LOCKED", "Seules la description complémentaire et l’échéance d’une offre encore ouverte sont modifiables.");
        }
        if (data.dateLimite() != null) {
            OfferPolicy.deadline(data.dateLimite(), dateDebut, today);
            dateLimite = data.dateLimite();
        }
        if (data.descriptionComplementaire() != null) {
            descriptionComplementaire = data.descriptionComplementaire();
        }
        updatedAt = now;
    }

    void submit(LocalDate today, Instant now) {
        require(OfferStatus.BROUILLON);
        OfferPolicy.schedule(typeOffre, dureeMois, dateDebut, dateFin, dateLimite, today);
        revisionSoumission++;
        transition(OfferStatus.EN_ATTENTE, now);
    }

    void decide(String rejection, LocalDate today, Instant now) {
        require(OfferStatus.EN_ATTENTE);
        if (rejection == null && dateLimite.isBefore(today)) {
            throw new ConflictException("OFFER_EXPIRED", "La date limite de l’offre est dépassée.");
        }
        motifRefus = rejection;
        transition(rejection == null ? OfferStatus.PUBLIEE : OfferStatus.REFUSEE, now);
    }

    void correct(Instant now) {
        require(OfferStatus.REFUSEE);
        motifRefus = null;
        transition(OfferStatus.BROUILLON, now);
    }

    public boolean close(Instant now) {
        if (statut != OfferStatus.PUBLIEE) return false;
        transition(OfferStatus.CLOTUREE, now);
        return true;
    }

    void require(OfferStatus expected) {
        if (statut != expected) {
            throw new ConflictException("OFFER_TRANSITION", "L’état de l’offre ne permet pas cette opération.");
        }
    }

    private void transition(OfferStatus target, Instant now) {
        statut = target;
        updatedAt = now;
    }

    public boolean targets(Long trackId) {
        return filieres.stream().anyMatch(track -> track.getId().equals(trackId));
    }

    public boolean openToApplicants(LocalDate today) {
        return statut == OfferStatus.PUBLIEE && !dateLimite.isBefore(today) && !anneeUniversitaire.isCloturee();
    }

    void rememberDurationBounds(int min, int max) {
        dureeMinAppliquee = min;
        dureeMaxAppliquee = max;
    }

    public boolean allowsDuration(int months) {
        return dureeMinAppliquee == null ? typeOffre.allows(months)
                : months >= dureeMinAppliquee && months <= dureeMaxAppliquee;
    }

    public Long getId() { return id; }
    public Entreprise getEntreprise() { return entreprise; }
    public AnneeUniversitaire getAnneeUniversitaire() { return anneeUniversitaire; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public String getDescriptionComplementaire() { return descriptionComplementaire; }
    public InternshipType getTypeOffre() { return typeOffre; }
    public int getDureeMois() { return dureeMois; }
    public LocalDate getDateDebut() { return dateDebut; }
    public LocalDate getDateFin() { return dateFin; }
    public LocalDate getDateLimite() { return dateLimite; }
    public String getLieu() { return lieu; }
    public String getVille() { return ville; }
    public int getNbPlaces() { return nbPlaces; }
    public OfferStatus getStatut() { return statut; }
    public String getMotifRefus() { return motifRefus; }
    int getRevisionSoumission() { return revisionSoumission; }
    Set<Filiere> getFilieres() { return filieres; }
    Set<Competence> getCompetences() { return competences; }
}
