package ma.ensa.stageensa.accounts;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class AccountDtos {

    private AccountDtos() {}

    public record StudentRegisterRequest(
            @NotBlank(message = "L'e-mail est obligatoire.")
            @Email(message = "Format d'e-mail invalide.")
            String email,
            @NotBlank(message = "Le mot de passe est obligatoire.")
            @Size(min = 8, max = 100, message = "Le mot de passe doit contenir au moins 8 caractères.")
            String password,
            @NotBlank(message = "Le nom est obligatoire.")
            @Size(max = 80)
            String nom,
            @NotBlank(message = "Le prénom est obligatoire.")
            @Size(max = 80)
            String prenom,
            @Size(max = 30)
            String telephone,
            @NotBlank(message = "Le numéro étudiant est obligatoire.")
            @Size(max = 40)
            String numeroEtudiant,
            @NotNull(message = "La filière est obligatoire.")
            Long filiereId,
            @NotNull(message = "L'année universitaire est obligatoire.")
            Long anneeUniversitaireId,
            @NotNull(message = "L'année d'étude est obligatoire.")
            @Min(1) @Max(5)
            Integer anneeEtude
    ) {}

    public record CompanyRegisterRequest(
            @NotBlank(message = "L'e-mail est obligatoire.")
            @Email(message = "Format d'e-mail invalide.")
            String email,
            @NotBlank(message = "Le mot de passe est obligatoire.")
            @Size(min = 8, max = 100, message = "Le mot de passe doit contenir au moins 8 caractères.")
            String password,
            @NotBlank(message = "Le nom du contact est obligatoire.")
            @Size(max = 80)
            String nom,
            @NotBlank(message = "Le prénom du contact est obligatoire.")
            @Size(max = 80)
            String prenom,
            @Size(max = 30)
            String telephone,
            @NotBlank(message = "La raison sociale est obligatoire.")
            @Size(max = 150)
            String raisonSociale,
            @NotBlank(message = "Le secteur est obligatoire.")
            @Size(max = 100)
            String secteur,
            @NotBlank(message = "La ville est obligatoire.")
            @Size(max = 80)
            String ville,
            @NotBlank(message = "Le nom du responsable est obligatoire.")
            @Size(max = 120)
            String responsableNom,
            @jakarta.validation.constraints.NotEmpty @Size(max = 40)
            java.util.Set<@jakarta.validation.constraints.Positive Long> filiereIds
    ) {}

    public record CreateTeacherRequest(
            @NotBlank(message = "L'e-mail est obligatoire.")
            @Email(message = "Format d'e-mail invalide.")
            String email,
            @NotBlank(message = "Le mot de passe temporaire est obligatoire.")
            @Size(min = 8, max = 100, message = "Le mot de passe doit contenir au moins 8 caractères.")
            String password,
            @NotBlank(message = "Le nom est obligatoire.")
            @Size(max = 80)
            String nom,
            @NotBlank(message = "Le prénom est obligatoire.")
            @Size(max = 80)
            String prenom,
            @Size(max = 30)
            String telephone,
            @Size(max = 120)
            String specialite,
            @Size(max = 120)
            String departement
    ) {}

    public record LoginRequest(
            @NotBlank(message = "L'e-mail est obligatoire.")
            @Email
            String email,
            @NotBlank(message = "Le mot de passe est obligatoire.")
            String password
    ) {}

    public record RejectReasonRequest(
            @NotBlank(message = "Le motif de refus est obligatoire.")
            @Size(max = 500)
            String motif
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Le nom est obligatoire.")
            @Size(max = 80)
            String nom,
            @NotBlank(message = "Le prénom est obligatoire.")
            @Size(max = 80)
            String prenom,
            @Size(max = 30)
            String telephone,
            // Étudiant
            @Size(max = 500)
            String liensPro,
            @Size(max = 100)
            List<@NotNull Long> competenceIds,
            // Entreprise
            @Size(max = 100)
            String secteur,
            @Size(max = 80)
            String ville,
            @Size(max = 120)
            String responsableNom,
            // Enseignant
            @Size(max = 120)
            String specialite,
            @Size(max = 120)
            String departement
    ) {}

    public record CompteSummaryDto(
            Long id,
            String email,
            Role role,
            String nom,
            String prenom,
            String telephone,
            boolean actif,
            Instant createdAt
    ) {}

    public record StudentListItemDto(
            Long compteId,
            Long etudiantId,
            String email,
            String nom,
            String prenom,
            String numeroEtudiant,
            String filiereCode,
            String filiereLibelle,
            int anneeEtude,
            boolean estDerniereAnnee,
            String anneeUniversitaire,
            boolean actif,
            boolean hasCv,
            Etudiant.Validation statutDossier,
            String motifDossier
    ) {}

    public record CompanyDto(
            Long compteId,
            Long entrepriseId,
            String email,
            String raisonSociale,
            String secteur,
            String ville,
            String responsableNom,
            Entreprise.StatutValidation statutValidation,
            String motifRefus,
            boolean actif
    ) {}

    public record TeacherDto(
            Long compteId,
            Long enseignantId,
            String email,
            String nom,
            String prenom,
            String telephone,
            String specialite,
            String departement,
            boolean actif
    ) {}

    public record MeResponseDto(
            Long id,
            String email,
            Role role,
            String nom,
            String prenom,
            String telephone,
            boolean actif,
            StudentProfileDetails etudiant,
            CompanyProfileDetails entreprise,
            TeacherProfileDetails enseignant,
            CoordinatorProfileDetails coordinateur
    ) {}

    public record StudentProfileDetails(
            Long etudiantId,
            String numeroEtudiant,
            String filiereCode,
            String filiereLibelle,
            Long filiereId,
            int anneeEtude,
            boolean estDerniereAnnee,
            String anneeUniversitaire,
            String liensPro,
            boolean hasCv,
            String cvOriginalName,
            List<CompetenceItem> competences,
            Etudiant.Validation statutDossier,
            String motifDossier
    ) {}

    public record CompetenceItem(Long id, String libelle) {}

    public record CompanyProfileDetails(
            Long entrepriseId,
            String raisonSociale,
            String secteur,
            String ville,
            String responsableNom,
            Entreprise.StatutValidation statutValidation,
            String motifRefus
    ) {}

    public record TeacherProfileDetails(
            Long enseignantId,
            String specialite,
            String departement
    ) {}

    public record CoordinatorProfileDetails(
            Long coordinateurId,
            Long filiereId,
            String filiereCode,
            String filiereLibelle
    ) {}
}
