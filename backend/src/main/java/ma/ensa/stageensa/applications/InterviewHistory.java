package ma.ensa.stageensa.applications;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "entretien_historique", uniqueConstraints = @UniqueConstraint(columnNames = {"entretien_id","revision"}))
class InterviewHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entretien_id", nullable = false)
    private Interview interview;
    private int revision;
    @Column(nullable = false, length = 20)
    private String action;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private InterviewStatus statut;
    @Column(nullable = false)
    private Instant dateHeure;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InterviewMode modalite;
    @Column(nullable = false, length = 255)
    private String lieuOuLien;
    @Column(name = "auteur_id", nullable = false)
    private Long auteurId;
    @Column(nullable = false)
    private Instant actionLe;

    protected InterviewHistory() {}

    InterviewHistory(Interview interview, String action, Long author, Instant now) {
        var meeting = interview.view();
        this.interview = interview;
        this.action = action;
        revision = meeting.revision();
        statut = meeting.statut();
        dateHeure = meeting.dateHeure();
        modalite = meeting.modalite();
        lieuOuLien = meeting.lieuOuLien();
        auteurId = author;
        actionLe = now;
    }

    ApplicationDtos.InterviewHistoryView view() {
        return new ApplicationDtos.InterviewHistoryView(revision, action, statut, dateHeure, modalite,
                lieuOuLien, auteurId, actionLe);
    }
}
