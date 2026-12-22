package ma.ensa.stageensa.conventions;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sequence_convention")
class ConventionSequence {
    @Id
    private int annee;
    private int dernier;
}
