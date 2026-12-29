package ma.ensa.stageensa.applications;

import jakarta.persistence.*;
import java.time.Instant;
import ma.ensa.stageensa.common.ConflictException;

@Entity
@Table(name = "entretien")
class Interview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidature_id", nullable = false, unique = true)
    private Application application;
    @Column(nullable = false)
    private Instant dateHeure;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InterviewMode modalite;
    @Column(nullable = false, length = 255)
    private String lieuOuLien;
    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private InterviewStatus statut;
    private int revision;
    private Instant actionLe;

    protected Interview() {}

    Interview(Application application, ApplicationDtos.InterviewRequest request, Instant now) {
        this.application = application;
        schedule(request, now);
    }

    private void schedule(ApplicationDtos.InterviewRequest request, Instant now) {
        dateHeure = request.dateHeure();
        modalite = request.modalite();
        lieuOuLien = request.lieuOuLien().strip();
        transition(InterviewStatus.PLANIFIE, now);
    }

    void reschedule(ApplicationDtos.InterviewChange change, Instant now) {
        checkRevision(change.revision());
        if (statut != InterviewStatus.PLANIFIE && statut != InterviewStatus.ANNULE) throw invalidTransition();
        schedule(change.schedule(), now);
    }

    void finish(InterviewStatus target, int expectedRevision, Instant now) {
        checkRevision(expectedRevision);
        if (statut != InterviewStatus.PLANIFIE) throw invalidTransition();
        if ((target == InterviewStatus.REALISE || target == InterviewStatus.ABSENT) && !now.isAfter(dateHeure)) {
            throw new ConflictException("INTERVIEW_TOO_EARLY", "L’heure prévue de l’entretien n’est pas passée.");
        }
        transition(target, now);
    }

    private void transition(InterviewStatus target, Instant now) {
        statut = target;
        actionLe = now;
        revision++;
    }

    private void checkRevision(int expected) {
        if (expected != revision) {
            throw new ConflictException("INTERVIEW_REVISION", "L’entretien a été modifié. Actualisez la candidature.");
        }
    }

    private ConflictException invalidTransition() {
        return new ConflictException("INTERVIEW_TRANSITION", "Cette action n’est pas disponible dans l’état actuel de l’entretien.");
    }

    Long applicationId() {
        return application.getId();
    }

    ApplicationDtos.InterviewView view() {
        return new ApplicationDtos.InterviewView(dateHeure, modalite, lieuOuLien, statut, revision, actionLe);
    }
}
