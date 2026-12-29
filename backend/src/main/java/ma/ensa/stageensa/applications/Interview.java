package ma.ensa.stageensa.applications;

import jakarta.persistence.*;
import java.time.Instant;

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

    protected Interview() {}

    Interview(Application application, ApplicationDtos.InterviewRequest request) {
        this.application = application;
        dateHeure = request.dateHeure();
        modalite = request.modalite();
        lieuOuLien = request.lieuOuLien().strip();
    }

    Long applicationId() {
        return application.getId();
    }

    ApplicationDtos.InterviewView view() {
        return new ApplicationDtos.InterviewView(dateHeure, modalite, lieuOuLien);
    }
}
