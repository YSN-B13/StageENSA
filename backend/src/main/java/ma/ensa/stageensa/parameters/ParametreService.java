package ma.ensa.stageensa.parameters;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.common.ResourceNotFoundException;
import ma.ensa.stageensa.offers.InternshipType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParametreService {
    private static final List<String> GRADE_THRESHOLDS = List.of(
            "NOTE_SEUIL_ADMISSION", "NOTE_SEUIL_ASSEZ_BIEN", "NOTE_SEUIL_BIEN", "NOTE_SEUIL_TRES_BIEN");

    private final ParametreConfigRepository repository;
    private final AuditService auditService;
    private final ClockProvider clockProvider;

    public ParametreService(
            ParametreConfigRepository repository,
            AuditService auditService,
            ClockProvider clockProvider) {
        this.repository = repository;
        this.auditService = auditService;
        this.clockProvider = clockProvider;
    }

    @Transactional(readOnly = true)
    public List<ParametreConfig> listAll() {
        return repository.findAllByOrderByCleAsc();
    }

    @Transactional(readOnly = true)
    public long getLongValue(String cle, long defaultValue) {
        return repository.findById(cle)
                .map(p -> p.getValeurNumerique().longValue())
                .orElse(defaultValue);
    }

    @Transactional
    public ParametreConfig update(String cle, @Valid UpdateParamRequest req, Long coordinatorCompteId) {
        for (var type : InternshipType.values()) {
            var keys = durationKeys(type);
            if (keys.contains(cle)) {
                var pair = repository.lockParameters(keys);
                var target = pair.stream().filter(p -> p.getCle().equals(cle)).findFirst().orElseThrow();
                var val = req.valeurNumerique();
                if (val.stripTrailingZeros().scale() > 0
                        || val.compareTo(BigDecimal.valueOf(type.minMonths())) < 0
                        || val.compareTo(BigDecimal.valueOf(type.maxMonths())) > 0) {
                    throw new BadRequestException("DURATION_RANGE", "La valeur doit être un nombre entier de mois dans les bornes du type de stage.");
                }
                var other = pair.stream().filter(p -> !p.getCle().equals(cle)).findFirst().orElseThrow().getValeurNumerique();
                if ((cle.equals(keys.getFirst()) ? val.compareTo(other) : other.compareTo(val)) > 0) {
                    throw new BadRequestException("DURATION_ORDER", "La durée minimale doit être inférieure ou égale à la durée maximale.");
                }
                assign(target, val, coordinatorCompteId);
                return target;
            }
        }
        if (GRADE_THRESHOLDS.contains(cle)) {
            var rows = repository.lockParameters(GRADE_THRESHOLDS);
            var param = rows.stream().filter(p -> p.getCle().equals(cle)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("PARAM_NOT_FOUND", "Seuil introuvable."));
            var current = thresholds(rows);
            BigDecimal val = req.valeurNumerique();
            var proposed = switch (cle) {
                case "NOTE_SEUIL_ADMISSION" -> new GradeThresholds(val, current.assezBien(), current.bien(), current.tresBien());
                case "NOTE_SEUIL_ASSEZ_BIEN" -> new GradeThresholds(current.admission(), val, current.bien(), current.tresBien());
                case "NOTE_SEUIL_BIEN" -> new GradeThresholds(current.admission(), current.assezBien(), val, current.tresBien());
                default -> new GradeThresholds(current.admission(), current.assezBien(), current.bien(), val);
            };
            if (proposed.admission().signum() < 0
                    || proposed.admission().compareTo(proposed.assezBien()) >= 0
                    || proposed.assezBien().compareTo(proposed.bien()) >= 0
                    || proposed.bien().compareTo(proposed.tresBien()) >= 0
                    || proposed.tresBien().compareTo(BigDecimal.valueOf(20)) > 0) {
                throw new BadRequestException("INVALID_THRESHOLD_ORDER",
                        "Les seuils doivent être strictement croissants et compris entre 0 et 20.");
            }
            assign(param, val, coordinatorCompteId);
            return param;
        }

        boolean weight = List.of("NOTE_POIDS_JURY", "NOTE_POIDS_TUTEUR").contains(cle);
        var weights = weight ? repository.lockGradeWeights() : List.<ParametreConfig>of();
        var target = weight ? weights.stream().filter(p -> p.getCle().equals(cle)).findFirst() : repository.findById(cle);
        ParametreConfig param = target
                .orElseThrow(() -> new ResourceNotFoundException("PARAM_NOT_FOUND", "Paramètre introuvable : " + cle));

        BigDecimal val = req.valeurNumerique();
        if (weight) {
            if (val.compareTo(BigDecimal.ZERO) <= 0 || val.compareTo(BigDecimal.ONE) >= 0) {
                throw new BadRequestException("INVALID_WEIGHT", "La pondération doit être comprise entre 0 et 1.");
            }
            var paired = weights.stream().filter(p -> !p.getCle().equals(cle)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("PARAM_NOT_FOUND", "Pondération complémentaire introuvable."));
            assign(paired, BigDecimal.ONE.subtract(val), coordinatorCompteId);
        }
        if ("CV_TAILLE_MAX_MO".equals(cle)
                && (val.stripTrailingZeros().scale() > 0 || val.compareTo(BigDecimal.valueOf(20)) > 0)) {
            throw new BadRequestException("INVALID_CV_SIZE", "La taille du CV doit être un entier de 1 à 20 Mo.");
        }
        if (List.of("CANDIDATURES_ACTIVES_MAX", "CONFIRMATION_DELAI_JOURS", "LETTRE_MOTIVATION_MAX_MO",
                "ENCADREMENT_MAX_PAR_ENSEIGNANT", "CONVENTION_ALERTE_JOURS", "RAPPORT_AVANCEMENT_FREQUENCE_JOURS",
                "RAPPORT_AVANCEMENT_DEPOT_APRES_FIN_JOURS", "RAPPORT_AVANCEMENT_TAILLE_MAX_MO",
                "CONVENTION_SIGNEE_TAILLE_MAX_MO", "RAPPORT_FINAL_TAILLE_MAX_MO", "SOUTENANCE_DUREE_MINUTES").contains(cle)) {
            int upper = cle.endsWith("_MO") ? 20 : 365;
            if (val.stripTrailingZeros().scale() > 0 || val.compareTo(BigDecimal.valueOf(upper)) > 0) {
                throw new BadRequestException("INVALID_PARAMETER_RANGE",
                        "Ce paramètre doit être un entier entre 1 et " + upper + ".");
            }
        }

        assign(param, val, coordinatorCompteId);
        return param;
    }

    public record DurationBounds(int min, int max) {}

    @Transactional(readOnly = true)
    public GradeThresholds gradeThresholds() {
        return thresholds(repository.findAllById(GRADE_THRESHOLDS));
    }

    private static GradeThresholds thresholds(List<ParametreConfig> rows) {
        var values = rows.stream().collect(java.util.stream.Collectors.toMap(
                ParametreConfig::getCle, ParametreConfig::getValeurNumerique));
        var defaults = GradeThresholds.DEFAULTS;
        return new GradeThresholds(
                values.getOrDefault(GRADE_THRESHOLDS.get(0), defaults.admission()),
                values.getOrDefault(GRADE_THRESHOLDS.get(1), defaults.assezBien()),
                values.getOrDefault(GRADE_THRESHOLDS.get(2), defaults.bien()),
                values.getOrDefault(GRADE_THRESHOLDS.get(3), defaults.tresBien()));
    }

    @Transactional(readOnly = true)
    public DurationBounds durationBounds(InternshipType type) {
        var keys = durationKeys(type);
        var entries = repository.findAllById(keys);
        return new DurationBounds(durationValue(entries, keys.getFirst(), type.minMonths()),
                durationValue(entries, keys.getLast(), type.maxMonths()));
    }

    private static int durationValue(List<ParametreConfig> entries, String key, int defaultValue) {
        return entries.stream().filter(entry -> key.equals(entry.getCle()))
                .map(entry -> entry.getValeurNumerique().intValueExact()).findFirst().orElse(defaultValue);
    }

    private static List<String> durationKeys(InternshipType type) {
        return List.of("DUREE_" + type.name() + "_MIN", "DUREE_" + type.name() + "_MAX");
    }

    private void assign(ParametreConfig param, BigDecimal value, Long author) {
        var previous = param.getValeurNumerique();
        param.setValeurNumerique(value);
        param.setUpdatedBy(author);
        param.setUpdatedAt(clockProvider.now());
        auditService.record("PARAMETRE", 0L, "MODIFICATION_" + param.getCle(),
                previous.toPlainString() + " → " + value.toPlainString(), author);
    }

    public record UpdateParamRequest(
            @NotNull(message = "La valeur est obligatoire.")
            @DecimalMin(value = "0.01", message = "La valeur doit être strictement positive.")
            @Digits(integer = 8, fraction = 2)
            BigDecimal valeurNumerique
    ) {}
}
