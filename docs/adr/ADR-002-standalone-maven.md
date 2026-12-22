# ADR-002 — StageENSA autonome avec Maven

**Décision approuvée pour la migration.** Le sujet académique conserve Spring Boot, React et MySQL et prévoit Maven parmi les outils. La demande de migration autorise le remplacement du build Ant et du déploiement WildFly. La référence historique est sauvegardée dans `950339e`.

- Maven Wrapper 3.9.11 compile en Java 25 avec Spring Boot 3.5.16. Tomcat embarqué fournit Servlet 6 et HikariCP fournit le pool JDBC. Les transactions JPA restent locales.
- La configuration du runtime est externe. Vite construit les ressources statiques servies par Tomcat avec l’API de la même origine. La navigation React emploie les fragments URL.
- Flyway applique le schéma et les référentiels sur base vierge. L’adoption d’une copie existante passe par un contrôle v7 et une commande de baseline explicite.
- Le JAR et le conteneur conservent MySQL et un répertoire privé séparé pour les documents. Les sessions et CSRF restent gérés côté serveur.

Le WAR WildFly reste une option de retour arrière reproductible depuis la référence Git. Un JAR construit avec Ant impliquerait de maintenir l’assemblage habituel à la main. Une montée à Spring Boot 4 étendrait le périmètre de validation.

Le build coordonné exige Node et un premier accès à Maven Central et au registre npm. Le JAR livré exige seulement Java, la configuration et les services utilisés. Docker installe le frontend dans une image Node versionnée puis assemble le JAR dans l’image Maven officielle verrouillée au digest. L’image d’exécution contient uniquement le JRE, le JAR et le répertoire privé.

## Retour arrière

Sauvegarder ensemble la base et les fichiers, arrêter les écritures, restaurer dans des volumes isolés et revalider les parcours avant la bascule. Pour revenir au WAR, pointer le WAR historique vers une restauration antérieure au changement, avec le répertoire correspondant. Reconcilier les écritures survenues après bascule avant de rouvrir les accès. Garder la sauvegarde et le WAR v7 d’origine en lecture seule.
