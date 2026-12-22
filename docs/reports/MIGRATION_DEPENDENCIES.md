# Inventaire de migration des dépendances Java

La référence WildFly est le manifeste du commit `950339e`. Les scopes compile et runtime étaient embarqués dans le WAR. Les scopes provided et test étaient fournis par le conteneur ou confinés au banc de tests. Le rôle historique est repris de la justification du manifeste. La colonne Maven correspond au graphe résolu, que la commande `dependency:tree` permet de reproduire et de déplier par parent.

| Coordonnées | Version et scope WAR | Version et scope Maven | Rôle historique |
|---|---|---|---|
| org.springframework.boot:spring-boot | 3.5.16 compile | 3.5.16 compile | Spring Boot core |
| org.springframework.boot:spring-boot-autoconfigure | 3.5.16 compile | 3.5.16 compile | Spring Boot auto-configuration |
| org.springframework.boot:spring-boot-starter | 3.5.16 compile | 3.5.16 compile | Spring Boot starter descriptor |
| org.springframework.boot:spring-boot-starter-web | 3.5.16 compile | 3.5.16 compile | Spring Web starter |
| org.springframework.boot:spring-boot-starter-security | 3.5.16 compile | 3.5.16 compile | Spring Security starter |
| org.springframework.boot:spring-boot-starter-data-jpa | 3.5.16 compile | 3.5.16 compile | Spring Data JPA starter |
| org.springframework.boot:spring-boot-starter-jdbc | 3.5.16 compile | 3.5.16 compile | Spring JDBC starter |
| org.springframework.boot:spring-boot-starter-json | 3.5.16 compile | 3.5.16 compile | Spring JSON starter |
| org.springframework.boot:spring-boot-starter-logging | 3.5.16 compile | 3.5.16 compile | Spring Logging starter |
| org.springframework.boot:spring-boot-starter-validation | 3.5.16 compile | 3.5.16 compile | Spring Validation starter |
| org.springframework:spring-core | 6.2.19 compile | 6.2.19 compile | Spring core |
| org.springframework:spring-beans | 6.2.19 compile | 6.2.19 compile | Spring beans |
| org.springframework:spring-context | 6.2.19 compile | 6.2.19 compile | Spring context and @Scheduled |
| org.springframework:spring-aop | 6.2.19 compile | 6.2.19 compile | Spring AOP |
| org.springframework:spring-aspects | 6.2.19 compile | 6.2.19 compile | Spring AspectJ integration |
| org.springframework:spring-expression | 6.2.19 compile | 6.2.19 compile | Spring SpEL |
| org.springframework:spring-jcl | 6.2.19 compile | 6.2.19 compile | Spring Commons Logging bridge |
| org.springframework:spring-jdbc | 6.2.19 compile | 6.2.19 compile | Spring JDBC |
| org.springframework:spring-orm | 6.2.19 compile | 6.2.19 compile | Spring ORM JPA integration |
| org.springframework:spring-tx | 6.2.19 compile | 6.2.19 compile | Spring transaction management |
| org.springframework:spring-web | 6.2.19 compile | 6.2.19 compile | Spring Web |
| org.springframework:spring-webmvc | 6.2.19 compile | 6.2.19 compile | Spring MVC REST controllers |
| org.springframework.security:spring-security-core | 6.5.11 compile | 6.5.11 compile | Spring Security core |
| org.springframework.security:spring-security-web | 6.5.11 compile | 6.5.11 compile | Spring Security web filters |
| org.springframework.security:spring-security-config | 6.5.11 compile | 6.5.11 compile | Spring Security Java config |
| org.springframework.security:spring-security-crypto | 6.5.11 compile | 6.5.11 compile | BCryptPasswordEncoder (RG1) |
| org.springframework.data:spring-data-commons | 3.5.13 compile | 3.5.13 compile | Spring Data commons |
| org.springframework.data:spring-data-jpa | 3.5.13 compile | 3.5.13 compile | Spring Data JPA repositories |
| org.hibernate.orm:hibernate-core | 6.6.53.Final compile | 6.6.53.Final compile | JPA provider |
| org.hibernate.common:hibernate-commons-annotations | 7.0.3.Final compile | 7.0.3.Final runtime | Hibernate annotations |
| org.hibernate.validator:hibernate-validator | 8.0.3.Final compile | 8.0.3.Final compile | Bean Validation provider |
| com.fasterxml.jackson.core:jackson-annotations | 2.21 compile | 2.21 compile | Jackson annotations |
| org.slf4j:slf4j-api | 2.0.18 compile | 2.0.18 compile | SLF4J API |
| org.slf4j:jul-to-slf4j | 2.0.18 compile | 2.0.18 compile | JUL to SLF4J bridge |
| ch.qos.logback:logback-core | 1.5.34 compile | 1.5.34 compile | Logback core |
| ch.qos.logback:logback-classic | 1.5.34 compile | 1.5.34 compile | Logback SLF4J backend |
| org.apache.logging.log4j:log4j-api | 2.24.3 compile | 2.24.3 compile | Log4j2 API |
| org.apache.logging.log4j:log4j-to-slf4j | 2.24.3 compile | 2.24.3 compile | Log4j2 to SLF4J bridge |
| io.micrometer:micrometer-commons | 1.15.12 compile | 1.15.12 compile | Micrometer commons |
| io.micrometer:micrometer-observation | 1.15.12 compile | 1.15.12 compile | Micrometer observation |
| jakarta.annotation:jakarta.annotation-api | 2.1.1 compile | 2.1.1 compile | Jakarta Annotations |
| jakarta.persistence:jakarta.persistence-api | 3.1.0 compile | 3.1.0 compile | Jakarta Persistence API |
| jakarta.transaction:jakarta.transaction-api | 2.0.1 compile | 2.0.1 compile | Jakarta Transaction API |
| jakarta.validation:jakarta.validation-api | 3.0.2 compile | 3.0.2 compile | Jakarta Validation API |
| jakarta.inject:jakarta.inject-api | 2.0.1 compile | 2.0.1 runtime | Jakarta Inject API |
| jakarta.activation:jakarta.activation-api | 2.1.4 compile | 2.1.4 compile | Jakarta Activation API |
| jakarta.xml.bind:jakarta.xml.bind-api | 4.0.0 compile | 4.0.5 compile | Jakarta XML Bind API |
| org.glassfish.jaxb:jaxb-runtime | 4.0.9 compile | 4.0.9 runtime | JAXB runtime for Hibernate |
| org.glassfish.jaxb:jaxb-core | 4.0.9 compile | 4.0.9 runtime | JAXB core for Hibernate |
| net.bytebuddy:byte-buddy | 1.17.8 compile | 1.17.8 runtime | Hibernate bytecode enhancement |
| org.antlr:antlr4-runtime | 4.13.2 compile | 4.13.2 compile | Hibernate HQL parser |
| org.aspectj:aspectjweaver | 1.9.22.1 compile | 1.9.25.1 compile | Spring AOP / @Transactional weaver |
| com.fasterxml:classmate | 1.5.1 compile | 1.7.3 compile | Hibernate Validator type resolution |
| io.smallrye:jandex | 3.2.0 compile | 3.2.0 runtime | Hibernate annotation indexing |
| org.jboss.logging:jboss-logging | 3.5.0.Final compile | 3.6.3.Final compile | Hibernate/Validator logging |
| org.yaml:snakeyaml | 2.4 compile | 2.4 compile | Spring Boot YAML config |
| jakarta.servlet:jakarta.servlet-api | 6.0.0 provided | Retiré ou fourni autrement | Provided by WildFly 41 |
| com.mysql:mysql-connector-j | 26.10.0 runtime | 26.10.0 runtime | MySQL JDBC driver matching 26.10.0 |
| com.zaxxer:HikariCP | 6.3.3 runtime | 6.3.3 compile | Connection pool if Spring datasource used |
| org.junit.platform:junit-platform-console-standalone | 1.13.4 test | Retiré ou fourni autrement | JUnit 5 test runner |
| org.springframework:spring-test | 6.2.19 test | 6.2.19 test | Spring TestContext / MockMvc |
| org.springframework.boot:spring-boot-test | 3.5.16 test | 3.5.16 test | Spring Boot test utilities |
| com.h2database:h2 | 2.3.232 test | 2.3.232 test | In-memory DB for unit/smoke tests |
| com.fasterxml.jackson.core:jackson-core | 2.21.9 compile | 2.21.9 compile | Jackson JSON core (patch CVE-2026-89425/89407) |
| com.fasterxml.jackson.core:jackson-databind | 2.21.9 compile | 2.21.9 compile | Jackson databind (patch CVE-2026-91777/68497/91776) |
| com.fasterxml.jackson.datatype:jackson-datatype-jdk8 | 2.21.9 compile | 2.21.9 compile | Jackson Optional/JDK8 |
| com.fasterxml.jackson.datatype:jackson-datatype-jsr310 | 2.21.9 compile | 2.21.9 compile | Jackson Java Time |
| com.fasterxml.jackson.module:jackson-module-parameter-names | 2.21.9 compile | 2.21.9 compile | Jackson parameter names |
| org.springframework:spring-context-support | 6.2.19 compile | 6.2.19 compile | Spring MailSender support (RG44) |
| jakarta.mail:jakarta.mail-api | 2.1.5 compile | Retiré ou fourni autrement | Jakarta Mail API (RG44) |
| org.eclipse.angus:angus-mail | 2.0.5 runtime | Retiré ou fourni autrement | Fournisseur Jakarta Mail séparé (RG44) |
| org.eclipse.angus:angus-activation | 2.0.2 runtime | 2.0.3 runtime | Angus Activation implementation |
| org.springframework.security:spring-security-test | 6.5.11 test | 6.5.11 test | Spring Security MockMvc test support |
| org.apache.pdfbox:pdfbox | 3.0.7 compile | 3.0.7 compile | Validation structurelle des CV PDF (F1.5) |
| org.apache.pdfbox:pdfbox-io | 3.0.7 compile | 3.0.7 compile | Entrées-sorties du parseur PDF |
| org.apache.pdfbox:fontbox | 3.0.7 compile | 3.0.7 compile | Dépendance de PDFBox pour les polices PDF |
