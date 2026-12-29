package ma.ensa.stageensa.offers;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import ma.ensa.stageensa.accounts.*;
import ma.ensa.stageensa.applications.ApplicationRepository;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.referentials.*;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class OfferService {
    public static final ZoneId MOROCCO = ZoneId.of("Africa/Casablanca");
    private final OfferRepository offers;
    private final ApplicationRepository applications;
    private final EntrepriseRepository companies;
    private final CoordinateurRepository coordinators;
    private final InscriptionUniversitaireRepository enrollments;
    private final FiliereRepository tracks;
    private final CompetenceRepository skills;
    private final ReferentialService referentials;
    private final AuditService audit;
    private final NotificationService notifications;
    private final ClockProvider clock;
    private final ParametreService parameters;
    private final RecruitmentAuthorizations authorizations;
    private final PublicationDecisions publications;

    public OfferService(OfferRepository offers, ApplicationRepository applications, EntrepriseRepository companies,
            CoordinateurRepository coordinators, InscriptionUniversitaireRepository enrollments, FiliereRepository tracks,
            CompetenceRepository skills, ReferentialService referentials, AuditService audit,
            NotificationService notifications, ClockProvider clock, ParametreService parameters,
            RecruitmentAuthorizations authorizations, PublicationDecisions publications) {
        this.offers = offers;
        this.applications = applications;
        this.companies = companies;
        this.coordinators = coordinators;
        this.enrollments = enrollments;
        this.tracks = tracks;
        this.skills = skills;
        this.referentials = referentials;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
        this.parameters = parameters;
        this.authorizations = authorizations;
        this.publications = publications;
    }

    @Transactional(readOnly = true)
    public Page<OfferDtos.View> list(CustomUserDetails user, OfferDtos.Filters filter, Pageable pageable) {
        var role = user.getRole();
        requireReader(role);
        Long owner = role == Role.ENTREPRISE ? user.getCompteId() : null;
        Long track = role == Role.COORDINATEUR ? coordinatorTrack(user) : null;
        Long student = role == Role.ETUDIANT ? user.getCompteId() : null;
        return offers.search(role == Role.ETUDIANT, today(), owner, track, student, filter.statut(),
                filter.typeOffre(), filter.entrepriseId(), filter.competenceId(), clean(filter.ville()),
                clean(filter.q()), PageRequest.of(pageable.getPageNumber(), Math.min(50, pageable.getPageSize())))
                .map(offer -> view(offer, user));
    }

    @Transactional(readOnly = true)
    public List<OfferDtos.Choice> catalogCompanies(CustomUserDetails user) {
        requireReader(user.getRole());
        return offers.catalogCompanies(today(), user.getRole() == Role.ETUDIANT ? user.getCompteId() : null,
                user.getRole() == Role.COORDINATEUR ? coordinatorTrack(user) : null,
                user.getRole() == Role.ENTREPRISE ? user.getCompteId() : null);
    }

    @Transactional(readOnly = true)
    public OfferDtos.View detail(Long id, CustomUserDetails user) {
        requireReader(user.getRole());
        Offer offer = offers.findById(id).orElseThrow(OfferService::notFound);
        switch (user.getRole()) {
            case ETUDIANT -> {
                var enrollment = enrollments.findByEtudiantCompteIdAndAnneeUniversitaireId(user.getCompteId(),
                        offer.getAnneeUniversitaire().getId());
                if (!offer.openToApplicants(today()) || enrollment.isEmpty()
                        || !publications.approved(offer, enrollment.orElseThrow().getFiliere().getId())) throw notFound();
            }
            case ENTREPRISE -> requireOwner(offer, user);
            case COORDINATEUR -> requireCoordinatorScope(offer, user);
            default -> throw new ForbiddenException("OFFER_SCOPE", "Accès à l’offre interdit.");
        }
        return view(offer, user);
    }

    public OfferDtos.View create(CustomUserDetails user, OfferDtos.Edit data) {
        Entreprise company = companies.findByCompteId(user.getCompteId())
                .orElseThrow(OfferService::companyForbidden);
        assertValidated(company);
        Offer offer = new Offer(company, clock.now());
        editDraft(offer, data);
        return view(offers.save(offer), user);
    }

    public OfferDtos.View update(Long id, CustomUserDetails user, OfferDtos.Edit data) {
        Offer offer = lockOwned(id, user);
        if (offer.getStatut() == OfferStatus.PUBLIEE) {
            offer.editPublished(data, today(), clock.now());
        } else {
            editDraft(offer, data);
        }
        return view(offer, user);
    }

    public OfferDtos.View submit(Long id, CustomUserDetails user) {
        Offer offer = lockOwned(id, user);
        assertValidated(offer.getEntreprise());
        var targets = offer.getFilieres().stream().map(Filiere::getId).collect(java.util.stream.Collectors.toSet());
        authorizations.requireAuthorized(offer.getEntreprise().getId(), targets);
        validateDuration(offer, offer.getTypeOffre(), offer.getDureeMois());
        offer.submit(today(), clock.now());
        publications.open(offer);
        return view(offer, user);
    }

    public OfferDtos.View correct(Long id, CustomUserDetails user) {
        Offer offer = lockOwned(id, user);
        offer.correct(clock.now());
        return view(offer, user);
    }

    public OfferDtos.View decide(Long id, CustomUserDetails user, String reason) {
        Offer offer = offers.findOneById(id).orElseThrow(OfferService::notFound);
        requireCoordinatorScope(offer, user);
        referentials.assertYearMutable(offer.getAnneeUniversitaire());
        if (offer.getStatut() != OfferStatus.PUBLIEE) offer.require(OfferStatus.EN_ATTENTE);
        var track = coordinatorTrack(user);
        if (reason == null) {
            assertValidated(offer.getEntreprise());
            authorizations.requireAuthorized(offer.getEntreprise().getId(), java.util.Set.of(track));
            if (offer.getDateLimite().isBefore(today())) throw new ConflictException("OFFER_EXPIRED", "Échéance dépassée.");
        }
        var now = clock.now();
        long decision = publications.decide(offer, track, user.getCompteId(), now, reason);
        var outcomes = publications.list(offer, null);
        boolean approved = outcomes.stream().anyMatch(d -> d.statut() == Entreprise.StatutValidation.VALIDEE);
        boolean pending = outcomes.stream().anyMatch(d -> d.statut() == Entreprise.StatutValidation.EN_ATTENTE);
        offer.reflectPublications(approved, pending, reason, now);
        String event = reason == null ? "OFFRE_VALIDEE" : "OFFRE_REFUSEE";
        audit.record("PUBLICATION_FILIERE", decision, event, reason, user.getCompteId());
        var owner = offer.getEntreprise().getCompte();
        var trackName = referentials.getFiliereOrThrow(track).getLibelle();
        notifications.notifyUser(owner.getId(), owner.getEmail(), event,
                reason == null ? "Offre publiée" : "Offre refusée",
                reason == null ? "Votre offre « " + offer.getTitre() + " » a été publiée dans " + trackName + "."
                        : "Votre offre « " + offer.getTitre() + " » a été refusée dans " + trackName + ". Motif : " + reason,
                event + "_FILIERE_" + decision);
        return view(offer, user);
    }

    public OfferDtos.View close(Long id, CustomUserDetails user) {
        Offer offer = lockOwned(id, user);
        offer.require(OfferStatus.PUBLIEE);
        offer.close(clock.now());
        return view(offer, user);
    }

    public void delete(Long id, CustomUserDetails user) {
        Offer offer = lockOwned(id, user);
        if (applications.existsByOfferId(id)) {
            throw new ConflictException("OFFER_HAS_APPLICATIONS", "Cette offre contient des candidatures. Clôturez-la pour conserver son historique.");
        }
        offers.delete(offer);
    }

    public void closeIfDue(Long id) {
        offers.findOneById(id).ifPresent(offer -> {
            if (offer.getStatut() != OfferStatus.PUBLIEE
                    || !referentials.lockAndCheckYearMutable(offer.getAnneeUniversitaire())) return;
            boolean expired = offer.getDateLimite().isBefore(today());
            if ((expired || applications.confirmed(id) >= offer.getNbPlaces()) && offer.close(clock.now())) {
                var company = offer.getEntreprise().getCompte();
                notifications.notifyUser(company.getId(), company.getEmail(), "OFFRE_CLOTUREE", "Offre clôturée",
                        expired ? "La date limite de « " + offer.getTitre() + " » est dépassée."
                                : "Toutes les places de « " + offer.getTitre() + " » sont confirmées.",
                        "CLOTURE_OFFRE_" + id);
            }
        });
    }

    private void editDraft(Offer offer, OfferDtos.Edit data) {
        if (clean(data.titre()) == null || clean(data.description()) == null || clean(data.lieu()) == null
                || clean(data.ville()) == null || data.typeOffre() == null || data.dureeMois() == null
                || data.dateDebut() == null || data.dateFin() == null || data.dateLimite() == null
                || data.anneeUniversitaireId() == null || data.nbPlaces() == null || data.nbPlaces() < 1
                || data.filiereIds() == null || data.filiereIds().isEmpty()
                || data.filiereIds().stream().anyMatch(java.util.Objects::isNull)) {
            throw new BadRequestException("OFFER_REQUIRED_FIELDS", "Renseignez tous les champs de l’offre et au moins une filière.");
        }
        var year = referentials.getAnneeOrThrow(data.anneeUniversitaireId());
        referentials.assertYearMutable(year);
        if (data.dateDebut().isBefore(year.getDateDebut()) || data.dateDebut().isAfter(year.getDateFin())) {
            throw new BadRequestException("OFFER_ACADEMIC_YEAR", "Le début du stage doit relever de l’année universitaire sélectionnée.");
        }
        OfferPolicy.schedule(data.typeOffre(), data.dureeMois(), data.dateDebut(), data.dateFin(),
                data.dateLimite(), today());
        validateDuration(offer, data.typeOffre(), data.dureeMois());
        var selectedTracks = tracks.findAllById(data.filiereIds());
        authorizations.requireAuthorized(offer.getEntreprise().getId(), data.filiereIds());
        var skillIds = data.competenceIds() == null ? List.<Long>of() : data.competenceIds();
        if (skillIds.stream().anyMatch(java.util.Objects::isNull)) {
            throw new BadRequestException("OFFER_REFERENTIAL", "Une compétence est inconnue.");
        }
        var selectedSkills = skills.findAllById(skillIds);
        if (selectedTracks.size() != data.filiereIds().size() || selectedTracks.stream().anyMatch(f -> !f.isActif())
                || selectedSkills.size() != skillIds.size()) {
            throw new BadRequestException("OFFER_REFERENTIAL", "Une filière ou compétence est indisponible.");
        }
        offer.editDraft(data, year, new HashSet<>(selectedTracks), new HashSet<>(selectedSkills), clock.now());
    }

    private void validateDuration(Offer offer, InternshipType type, int months) {
        var bounds = parameters.durationBounds(type);
        if (months < bounds.min() || months > bounds.max()) {
            throw new BadRequestException("OFFER_DURATION",
                    "La durée de ce stage doit être comprise entre " + bounds.min() + " et " + bounds.max() + " mois.");
        }
        offer.rememberDurationBounds(bounds.min(), bounds.max());
    }

    private OfferDtos.View view(Offer o, CustomUserDetails user) {
        boolean company = user.getRole() == Role.ENTREPRISE;
        boolean student = user.getRole() == Role.ETUDIANT;
        var enrollment = student ? enrollments.findByEtudiantCompteIdAndAnneeUniversitaireId(user.getCompteId(),
                o.getAnneeUniversitaire().getId()).orElse(null) : null;
        Long track = student ? (enrollment == null ? null : enrollment.getFiliere().getId())
                : company ? null : coordinatorTrack(user);
        Boolean eligible = student ? enrollment != null && (o.getTypeOffre() != InternshipType.PFE || enrollment.isEstDerniereAnnee()) : null;
        return new OfferDtos.View(o.getId(), o.getEntreprise().getId(), o.getEntreprise().getRaisonSociale(),
                o.getAnneeUniversitaire().getId(), o.getAnneeUniversitaire().getLibelle(), o.getTitre(),
                o.getDescription(), o.getDescriptionComplementaire(), o.getTypeOffre(), o.getDureeMois(),
                o.getDateDebut(), o.getDateFin(), o.getDateLimite(), o.getLieu(), o.getVille(), o.getNbPlaces(),
                company ? applications.reserved(o.getId(), clock.now()) : null,
                company ? applications.confirmed(o.getId()) : null,
                o.getFilieres().stream().filter(f -> company || f.getId().equals(track))
                        .map(f -> new OfferDtos.Choice(f.getId(), f.getLibelle()))
                        .sorted(Comparator.comparing(OfferDtos.Choice::libelle)).toList(),
                o.getCompetences().stream().map(c -> new OfferDtos.Choice(c.getId(), c.getLibelle()))
                        .sorted(Comparator.comparing(OfferDtos.Choice::libelle)).toList(),
                o.getStatut(), company ? o.getMotifRefus() : null, eligible, o.getAnneeUniversitaire().isCloturee(),
                student ? List.of() : publications.list(o, track));
    }

    private Offer lockOwned(Long id, CustomUserDetails user) {
        Offer offer = offers.findOneById(id).orElseThrow(OfferService::notFound);
        requireOwner(offer, user);
        referentials.assertYearMutable(offer.getAnneeUniversitaire());
        return offer;
    }

    private static void requireReader(Role role) {
        if (role == Role.ENSEIGNANT) throw new ForbiddenException("OFFER_SCOPE", "Accès aux offres interdit.");
    }

    private static void requireOwner(Offer offer, CustomUserDetails user) {
        if (user.getRole() != Role.ENTREPRISE || !offer.getEntreprise().getCompte().getId().equals(user.getCompteId())) {
            throw new ForbiddenException("OFFER_SCOPE", "Cette offre appartient à une autre entreprise.");
        }
    }

    private void requireCoordinatorScope(Offer offer, CustomUserDetails user) {
        if (user.getRole() != Role.COORDINATEUR || !offer.targets(coordinatorTrack(user))) {
            throw new ForbiddenException("OFFER_SCOPE", "Cette offre est hors de votre filière.");
        }
    }

    private Long coordinatorTrack(CustomUserDetails user) {
        return coordinators.findByCompteId(user.getCompteId()).map(c -> c.getFiliere().getId())
                .orElseThrow(() -> new ForbiddenException("OFFER_SCOPE", "Aucune filière de coordination."));
    }

    private static void assertValidated(Entreprise company) {
        if (company.getStatutValidation() != Entreprise.StatutValidation.VALIDEE) throw companyForbidden();
    }

    private static ForbiddenException companyForbidden() {
        return new ForbiddenException("COMPANY_NOT_VALIDATED", "Une entreprise validée est requise pour publier une offre.");
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("OFFER_NOT_FOUND", "Offre introuvable.");
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    public LocalDate today() {
        return LocalDate.ofInstant(clock.now(), MOROCCO);
    }
}
