package ma.ensa.stageensa.applications;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import ma.ensa.stageensa.offers.InternshipType;

public final class ApplicationDtos {
    private ApplicationDtos() {}

    public record Submission(@NotNull @Positive Long offreId, @Size(max = 2000) String message) {}
    public record InterviewRequest(@NotNull Instant dateHeure, @NotNull InterviewMode modalite,
            @NotBlank @Size(max = 255) String lieuOuLien) {}
    public record InterviewChange(@NotNull @PositiveOrZero Integer revision, @NotNull Instant dateHeure,
            @NotNull InterviewMode modalite, @NotBlank @Size(max = 255) String lieuOuLien) {
        InterviewRequest schedule() { return new InterviewRequest(dateHeure, modalite, lieuOuLien); }
    }
    public record InterviewAction(@NotNull @PositiveOrZero Integer revision) {}
    public record InterviewView(Instant dateHeure, InterviewMode modalite, String lieuOuLien,
            InterviewStatus statut, int revision, Instant actionLe) {}
    public record InterviewHistoryView(int revision, String action, InterviewStatus statut, Instant dateHeure,
            InterviewMode modalite, String lieuOuLien, Long auteurId, Instant actionLe) {}
    public record View(Long id, Long offreId, String offre, String entreprise, InternshipType typeOffre,
            String etudiant, String filiere, String anneeUniversitaire, ApplicationStatus statut,
            String message, String motifRefus, String cvNom, String lettreNom, InterviewView entretien,
            Instant deposeeLe, Instant accepteeLe, Instant confirmationDeadline, Instant confirmeeLe,
            boolean expirationAtteinte, boolean anneeArchivee, Long conventionId) {}
}
