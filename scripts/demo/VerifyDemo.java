import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

final class VerifyDemo {
    private static final Map<String, Integer> COUNTS = Map.ofEntries(
            Map.entry("filiere", 2), Map.entry("coordinateur", 2), Map.entry("etudiant", 40),
            Map.entry("enseignant", 10), Map.entry("entreprise", 15), Map.entry("offre", 40),
            Map.entry("candidature", 100), Map.entry("entretien", 30), Map.entry("convention", 20),
            Map.entry("rapport_avancement", 40), Map.entry("evaluation_tuteur", 12), Map.entry("soutenance", 8),
            Map.entry("salle", 4), Map.entry("annee_universitaire", 2), Map.entry("compte", 67), Map.entry("tuteur", 15));

    static void check(Connection connection, Path storage) throws Exception {
        for (var entry : COUNTS.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            require(connection, "select count(*) from " + entry.getKey(), entry.getValue(), entry.getKey());
        }
        require(connection, "select count(*) from flyway_schema_history where success", 13, "Migrations Flyway");
        require(connection, "select count(*) from etudiant where statut_validation='VALIDE'", 40,
                "Dossiers étudiants validés");
        require(connection, """
                select count(*) from candidature c join entretien e on e.candidature_id=c.id
                where c.statut in ('ACCEPTEE','CONFIRMEE','REFUSEE') and coalesce(e.statut,'')<>'REALISE'
                """, 0, "Décisions précédées d’un entretien réalisé");
        require(connection, """
                select count(*) from convention c where c.pdf_valide is not null and not exists (
                  select 1 from convention_version v where v.convention_id=c.id
                  and v.version_document=1 and v.empreinte=lower(sha2(c.pdf_valide,256)))
                """, 0, "Empreintes des PDF de convention");
        for (String track : List.of("IID", "GI")) {
            require(connection, """
                    select count(*) from inscription_universitaire i join filiere f on f.id=i.filiere_id
                    where f.code='%s'
                    """.formatted(track), 20, "Étudiants " + track);
            require(connection, """
                    select count(*) from coordinateur c join filiere f on f.id=c.filiere_id where f.code='%s'
                    """.formatted(track), 1, "Coordination " + track);
        }
        require(connection, "select count(*) from annee_universitaire where active and not cloturee", 1, "Année active");
        require(connection, "select count(*) from annee_universitaire where cloturee and not active", 1, "Année archivée");
        require(connection, "select count(distinct statut_validation) from entreprise", 3, "États entreprise");
        require(connection, "select count(distinct statut) from offre", 5, "États offre");
        require(connection, "select count(distinct statut) from candidature", 6, "États candidature");
        require(connection, "select count(distinct statut) from convention", 3, "États convention");
        require(connection, "select count(distinct lu) from notification", 2, "Notifications lues et non lues");
        require(connection, "select count(*) from entretien where date_heure >= '2026-12-27'", 2, "Entretiens à venir");
        require(connection, "select count(*) from soutenance where date_heure_debut >= '2026-12-27'", 4, "Soutenances à venir");
        require(connection, "select count(*) from proces_verbal", 4, "PV validés");
        require(connection, "select count(*) from compte where email not like '%@example.test'", 0, "Adresses externes");
        require(connection, """
                select count(*) from entreprise e where not exists (select 1 from tuteur t
                    where t.entreprise_id=e.id and t.email like '%@example.test')
                """, 0, "Entreprises sans tuteur fictif");
        require(connection, "select count(*) from (select email from compte group by email having count(*)>1) d", 0, "E-mails en double");
        require(connection, "select count(*) from (select numero_etudiant from etudiant group by numero_etudiant having count(*)>1) d", 0, "Numéros en double");
        require(connection, """
                select count(*) from (select etudiant_id,offre_id from candidature group by etudiant_id,offre_id having count(*)>1) d
                """, 0, "Candidatures en double");
        require(connection, """
                select count(*) from offre where date_limite >= date_debut or date_debut >= date_fin
                   or date_fin <> date_add(date_debut, interval duree_mois month)
                """, 0, "Dates des offres incohérentes");
        require(connection, """
                select count(*) from candidature c join inscription_universitaire i on i.id=c.inscription_id
                where (c.type_offre='PFE' and not i.est_derniere_annee)
                   or not exists (select 1 from offre_publication_filiere f join offre o on o.id=f.offre_id
                        where f.offre_id=c.offre_id and f.filiere_id=i.filiere_id
                        and f.revision=o.revision_soumission and f.statut='VALIDEE')
                """, 0, "Candidatures hors filière ou niveau");
        require(connection, """
                select count(*) from candidature c left join convention v on v.candidature_id=c.id
                where (c.statut='CONFIRMEE') <> (v.id is not null)
                   or c.confirmed_at is not null and (c.confirmed_at<c.accepted_at or c.confirmed_at>=c.confirmation_deadline)
                """, 0, "Conventions ou confirmations incohérentes");
        require(connection, """
                select count(*) from (select o.id from offre o join candidature c on c.offre_id=o.id
                 where c.statut in ('ACCEPTEE','CONFIRMEE') group by o.id,o.nb_places having count(*)>o.nb_places) exceeded
                """, 0, "Capacité des offres dépassée");
        require(connection, """
                select count(*) from (select c.etudiant_id from candidature c
                 where c.statut in ('SOUMISE','EN_EXAMEN','ENTRETIEN')
                 group by c.etudiant_id having count(*)>5) exceeded
                """, 0, "Plafond de candidatures actives dépassé");
        require(connection, """
                select count(*) from convention where (statut='SIGNEE' and (encadrant_id is null or tuteur_id is null
                    or signee_le is null or date(signee_le)>=date_debut)) or date(validee_le)>=date_debut
                """, 0, "Signatures ou validations tardives");
        require(connection, """
                select count(*) from rapport_avancement r join convention c on c.id=r.convention_id
                where date(r.depose_le) < c.date_debut or date(r.depose_le) > date_add(c.date_fin, interval c.delai_rapports day)
                """, 0, "Rapports hors fenêtre");
        require(connection, """
                select count(*) from evaluation_tuteur e join convention c on c.id=e.convention_id
                where date(e.created_at)<=c.date_fin
                """, 0, "Évaluations prématurées");
        require(connection, """
                select count(*) from soutenance s join convention c on s.convention_id=c.id
                join candidature a on a.id=c.candidature_id join rapport_final r on r.convention_id=c.id
                where a.type_offre<>'PFE' or date(s.date_heure_debut)<=c.date_fin or r.depose_le>=s.date_heure_debut
                   or timestampdiff(minute,s.date_heure_debut,s.date_heure_fin)<>45
                   or (select count(*) from membre_jury m where m.soutenance_id=s.id)<>3
                   or not exists (select 1 from membre_jury m where m.soutenance_id=s.id and m.enseignant_id=c.encadrant_id)
                """, 0, "Soutenances hors règles");
        require(connection, """
                select count(*) from soutenance s join soutenance other on s.id<other.id
                 and s.date_heure_debut<other.date_heure_fin and other.date_heure_debut<s.date_heure_fin
                where s.salle_id=other.salle_id or exists (
                    select 1 from membre_jury a join membre_jury b on b.enseignant_id=a.enseignant_id
                    where a.soutenance_id=s.id and b.soutenance_id=other.id)
                """, 0, "Chevauchements de salle ou de jury");

        verifyForeignKeys(connection);
        Path root = storage.toRealPath();
        int pdfs = 0;
        try (var statement = connection.createStatement(); var paths = statement.executeQuery("""
                select cv_path as path from etudiant union all select cv_path from candidature
                union all select lettre_path from candidature
                union all select chemin from convention_document_signe union all select chemin from rapport_avancement
                union all select chemin from rapport_final
                """)) {
            while (paths.next()) {
                String path = paths.getString(1);
                if (path == null) continue;
                Path file = root.resolve(path).normalize().toRealPath();
                if (!file.startsWith(root)) throw new IllegalStateException("Document hors du stockage privé.");
                try (var document = Loader.loadPDF(file.toFile())) {
                    checkPdf(document);
                    pdfs++;
                }
            }
        }
        int storedFiles = pdfs;
        try (var statement = connection.createStatement(); var blobs = statement.executeQuery("""
                select pdf_valide from convention where pdf_valide is not null
                union all select pdf from proces_verbal
                """)) {
            while (blobs.next()) {
                try (var document = Loader.loadPDF(blobs.getBytes(1))) {
                    checkPdf(document);
                    pdfs++;
                }
            }
        }
        if (pdfs != 328) throw new IllegalStateException("Nombre de PDF : " + pdfs);
        try (var files = Files.walk(root)) {
            if (files.filter(Files::isRegularFile).count() != storedFiles) {
                throw new IllegalStateException("Le stockage comporte des fichiers manquants ou non référencés.");
            }
        }
        System.out.printf("PDF lisibles : %d (%d fichiers privés et %d documents en base)%n",
                pdfs, storedFiles, pdfs - storedFiles);
        for (String[] item : List.of(new String[] {"entreprise","statut_validation"}, new String[] {"offre","statut"},
                new String[] {"candidature","statut"}, new String[] {"convention","statut"}, new String[] {"notification","lu"})) {
            try (var statement = connection.createStatement(); var rows = statement.executeQuery(
                    "select " + item[1] + ",count(*) from " + item[0] + " group by " + item[1] + " order by " + item[1])) {
                while (rows.next()) System.out.printf("%s %s : %d%n", item[0], rows.getString(1), rows.getInt(2));
            }
        }
    }

    private static void verifyForeignKeys(Connection connection) throws Exception {
        record Key(String child, String parent, String name) {}
        Map<Key, List<String>> comparisons = new LinkedHashMap<>();
        Map<Key, List<String>> notNull = new LinkedHashMap<>();
        try (var statement = connection.createStatement(); var rows = statement.executeQuery("""
                select table_name, referenced_table_name, constraint_name, column_name, referenced_column_name
                from information_schema.key_column_usage where table_schema=database() and referenced_table_name is not null
                order by table_name, constraint_name, ordinal_position
                """)) {
            while (rows.next()) {
                var key = new Key(identifier(rows.getString(1)), identifier(rows.getString(2)), rows.getString(3));
                String child = "c." + identifier(rows.getString(4));
                comparisons.computeIfAbsent(key, unused -> new ArrayList<>()).add("p." + identifier(rows.getString(5)) + "=" + child);
                notNull.computeIfAbsent(key, unused -> new ArrayList<>()).add(child + " is not null");
            }
        }
        for (var entry : comparisons.entrySet()) {
            var key = entry.getKey();
            require(connection, "select count(*) from " + key.child() + " c where " + String.join(" and ", notNull.get(key))
                    + " and not exists (select 1 from " + key.parent() + " p where " + String.join(" and ", entry.getValue()) + ")",
                    0, key.name());
        }
        System.out.printf("Clés étrangères contrôlées : %d%n", comparisons.size());
    }

    private static String identifier(String value) {
        if (!value.matches("[a-zA-Z0-9_]+")) throw new IllegalArgumentException("Identifiant MySQL inattendu.");
        return "`" + value + "`";
    }

    private static void checkPdf(PDDocument document) {
        if (document.isEncrypted() || document.getNumberOfPages() == 0) throw new IllegalStateException("PDF illisible.");
    }

    private static void require(Connection connection, String query, int expected, String label) throws Exception {
        try (var statement = connection.createStatement(); var rows = statement.executeQuery(query)) {
            if (!rows.next() || rows.getInt(1) != expected) throw new IllegalStateException("Contrôle en échec : " + label);
        }
    }
}
