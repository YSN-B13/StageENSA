package ma.ensa.stageensa.conventions;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "avenant_convention", uniqueConstraints = @UniqueConstraint(columnNames = {"convention_id", "numero_avenant"}))
class Avenant {
    enum Status { BROUILLON, A_VALIDER, APPROUVEE, REFUSEE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long conventionId;
    int numeroAvenant;
    Long auteurId;
    @Column(length = 180)
    String objet;
    @Column(length = 500)
    String motif;
    @Column(length = 255)
    String sujet;
    @Column(columnDefinition = "text")
    String missions;
    LocalDate dateDebut;
    LocalDate dateFin;
    boolean gratificationPrevue;
    @Column(precision = 10, scale = 2)
    BigDecimal montantMensuel;
    @Enumerated(EnumType.STRING) @Column(length = 20)
    Status statut = Status.BROUILLON;
    @Column(length = 500)
    String motifRefus;
    Instant decidedAt;
    Instant createdAt;

    ConventionDtos.Details details() {
        return new ConventionDtos.Details(sujet, missions, dateDebut, dateFin, gratificationPrevue, montantMensuel);
    }
}
