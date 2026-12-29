package ma.ensa.stageensa.offers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class OfferDtos {
    private OfferDtos() {}

    public record Edit(@Size(max = 180) String titre, @Size(max = 6000) String description,
            @Size(max = 4000) String descriptionComplementaire, InternshipType typeOffre,
            @Positive Integer dureeMois, LocalDate dateDebut, LocalDate dateFin, LocalDate dateLimite,
            @Size(max = 120) String lieu, @Size(max = 80) String ville, @Positive Integer nbPlaces,
            @Positive Long anneeUniversitaireId, @Size(max = 40) Set<@Positive Long> filiereIds,
            @Size(max = 100) Set<@Positive Long> competenceIds) {

        boolean changesProtectedFields() {
            return titre != null || description != null || typeOffre != null || dureeMois != null
                    || dateDebut != null || dateFin != null || lieu != null || ville != null
                    || nbPlaces != null || anneeUniversitaireId != null || filiereIds != null || competenceIds != null;
        }
    }

    public record Motif(@NotBlank @Size(max = 500) String motif) {}
    public record Choice(Long id, String libelle) {}
    public record Filters(@Size(max = 180) String q, InternshipType typeOffre,
            @Size(max = 80) String ville, Long entrepriseId, Long competenceId, OfferStatus statut) {}

    public record View(Long id, Long entrepriseId, String entreprise, Long anneeUniversitaireId,
            String anneeUniversitaire, String titre, String description, String descriptionComplementaire,
            InternshipType typeOffre, int dureeMois, LocalDate dateDebut, LocalDate dateFin, LocalDate dateLimite,
            String lieu, String ville, int nbPlaces, Long placesReservees, Long confirmations,
            List<Choice> filieres, List<Choice> competences, OfferStatus statut, String motifRefus,
            Boolean eligible, boolean anneeArchivee, List<PublicationDecisions.Decision> publications) {}
}
