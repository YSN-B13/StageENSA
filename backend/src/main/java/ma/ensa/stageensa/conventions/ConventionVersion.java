package ma.ensa.stageensa.conventions;

import jakarta.persistence.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Entity
@Table(name = "convention_version", uniqueConstraints = @UniqueConstraint(columnNames = {"convention_id", "version_document"}))
class ConventionVersion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, updatable = false)
    Long conventionId;
    @Column(nullable = false, updatable = false)
    int versionDocument;
    @Column(nullable = false, updatable = false, length = 64, columnDefinition = "CHAR(64)")
    String empreinte;
    @Lob @Column(nullable = false, updatable = false, columnDefinition = "LONGBLOB")
    byte[] pdfOriginal;
    @Lob @Column(columnDefinition = "LONGBLOB")
    byte[] pdfFinal;

    protected ConventionVersion() {}

    ConventionVersion(Long conventionId, int versionDocument, byte[] pdf) {
        this.conventionId = conventionId;
        this.versionDocument = versionDocument;
        this.pdfOriginal = pdf;
        this.empreinte = fingerprint(pdf);
    }

    static String fingerprint(byte[] pdf) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(pdf));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
