package ma.ensa.stageensa.parameters;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "parametre_config")
public class ParametreConfig {

    @Id
    @Column(length = 60)
    private String cle;

    @Column(name = "valeur_numerique", nullable = false, precision = 10, scale = 2)
    private BigDecimal valeurNumerique;

    @Column(nullable = false, length = 30)
    private String unite;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ParametreConfig() {}

    public ParametreConfig(String cle, BigDecimal valeurNumerique, String unite, String description, Instant updatedAt) {
        this.cle = cle;
        this.valeurNumerique = valeurNumerique;
        this.unite = unite;
        this.description = description;
        this.updatedAt = updatedAt;
    }

    public String getCle() { return cle; }
    public BigDecimal getValeurNumerique() { return valeurNumerique; }
    public void setValeurNumerique(BigDecimal valeurNumerique) { this.valeurNumerique = valeurNumerique; }
    public String getUnite() { return unite; }
    public String getDescription() { return description; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
