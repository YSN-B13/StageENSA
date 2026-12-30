package ma.ensa.stageensa.notifications;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "notification_outbox")
public class NotificationOutbox {

    public enum StatutOutbox { EN_ATTENTE, ENVOYEE, ECHEC }
    private static final String UNCERTAIN_DELIVERY = "SMTP_RESULTAT_INCERTAIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dedup_key", unique = true, length = 120)
    private String dedupKey;

    @Column(name = "destinataire_email", nullable = false, length = 190)
    private String destinataireEmail;

    @Column(nullable = false, length = 200)
    private String sujet;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String corps;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutOutbox statut = StatutOutbox.EN_ATTENTE;

    @Column(nullable = false)
    private int tentatives = 0;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected NotificationOutbox() {}

    public NotificationOutbox(String dedupKey, String destinataireEmail, String sujet, String corps, Instant createdAt) {
        this.dedupKey = dedupKey;
        this.destinataireEmail = destinataireEmail;
        this.sujet = sujet;
        this.corps = corps;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getDestinataireEmail() { return destinataireEmail; }
    public String getSujet() { return sujet; }
    public String getCorps() { return corps; }
    public StatutOutbox getStatut() { return statut; }
    public void setStatut(StatutOutbox statut) { this.statut = statut; }
    public int getTentatives() { return tentatives; }
    public Instant getCreatedAt() { return createdAt; }

    void recordSendFailure(String error, boolean uncertain) {
        tentatives++;
        // Conserver la trace d'une remise potentielle, même après une erreur ultérieure ou une reprise.
        if (uncertain || UNCERTAIN_DELIVERY.equals(lastError)) {
            lastError = UNCERTAIN_DELIVERY;
        } else {
            lastError = error;
        }
    }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
}
