package ma.ensa.stageensa.conventions;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "convention_document_signe", uniqueConstraints = @UniqueConstraint(columnNames = {"convention_id", "version"}))
class SignedDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    Long conventionId;
    @Column(nullable = false)
    int version;
    @Column(nullable = false)
    int versionPdfValide = 1;
    @Column(nullable = false, length = 255)
    String chemin;
    @Column(nullable = false, length = 150)
    String nomFichier;
    @Column(nullable = false)
    Long auteurId;
    @Column(nullable = false)
    Instant deposeLe;
}
