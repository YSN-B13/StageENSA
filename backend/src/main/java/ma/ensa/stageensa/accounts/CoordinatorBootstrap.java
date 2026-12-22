package ma.ensa.stageensa.accounts;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.referentials.FiliereRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"mysql", "mysql-test"})
@ConditionalOnProperty(name = "stageensa.bootstrap.enabled", havingValue = "true")
public class CoordinatorBootstrap implements ApplicationRunner {
    private final CompteRepository accounts;
    private final CoordinateurRepository coordinators;
    private final FiliereRepository filieres;
    private final PasswordEncoder encoder;
    private final ClockProvider clock;
    private final Environment settings;

    public CoordinatorBootstrap(CompteRepository accounts, CoordinateurRepository coordinators,
            FiliereRepository filieres, PasswordEncoder encoder, ClockProvider clock, Environment settings) {
        this.accounts = accounts;
        this.coordinators = coordinators;
        this.filieres = filieres;
        this.encoder = encoder;
        this.clock = clock;
        this.settings = settings;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        filieres.lockFirstForBootstrap().orElseThrow(() -> new IllegalStateException("Chargez les référentiels avant le bootstrap."));
        if (accounts.existsByRole(Role.COORDINATEUR)) {
            return;
        }
        String email = required("email").toLowerCase(Locale.ROOT);
        String password = settings.getRequiredProperty("stageensa.bootstrap.password");
        String name = required("nom");
        String firstName = required("prenom");
        String filiereCode = required("filiere");
        if (email.length() > 190 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72
                || name.length() > 80 || firstName.length() > 80) {
            throw new IllegalStateException("Configuration du coordinateur initial invalide.");
        }
        var filiere = filieres.findByCode(filiereCode).filter(f -> f.isActif())
                .orElseThrow(() -> new IllegalStateException("Filière de bootstrap indisponible."));
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("Adresse de bootstrap déjà attribuée.");
        }
        var account = accounts.save(new Compte(email, encoder.encode(password),
                Role.COORDINATEUR, name, firstName, null, clock.now()));
        coordinators.save(new Coordinateur(account, filiere));
    }

    private String required(String field) {
        String value = settings.getRequiredProperty("stageensa.bootstrap." + field).strip();
        if (value.isEmpty()) {
            throw new IllegalStateException("Champ de bootstrap obligatoire manquant.");
        }
        return value;
    }
}
