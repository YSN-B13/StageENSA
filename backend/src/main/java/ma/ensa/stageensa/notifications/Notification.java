package ma.ensa.stageensa.notifications;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "destinataire_compte_id", nullable = false)
    private Long destinataireCompteId;

    @Column(name = "type_evenement", nullable = false, length = 50)
    private String typeEvenement;

    @Column(nullable = false, length = 180)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(nullable = false)
    private boolean lu = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Notification() {}

    public Notification(Long destinataireCompteId, String typeEvenement, String titre, String message, Instant createdAt) {
        this.destinataireCompteId = destinataireCompteId;
        this.typeEvenement = typeEvenement;
        this.titre = titre;
        this.message = message;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getDestinataireCompteId() { return destinataireCompteId; }
    public String getTypeEvenement() { return typeEvenement; }
    public String getTitre() { return titre; }
    public String getMessage() { return message; }
    public boolean isLu() { return lu; }
    public void setLu(boolean lu) { this.lu = lu; }
    public Instant getCreatedAt() { return createdAt; }
}
