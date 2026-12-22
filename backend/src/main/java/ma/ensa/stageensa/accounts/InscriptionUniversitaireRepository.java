package ma.ensa.stageensa.accounts;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InscriptionUniversitaireRepository extends JpaRepository<InscriptionUniversitaire, Long> {
    Optional<InscriptionUniversitaire> findByEtudiantCompteIdAndAnneeUniversitaireId(Long compteId, Long anneeId);
    Optional<InscriptionUniversitaire> findTopByEtudiantIdOrderByAnneeUniversitaireDateDebutDesc(Long etudiantId);
    List<InscriptionUniversitaire> findByEtudiantIdOrderByAnneeUniversitaireDateDebutDesc(Long etudiantId);

    @Query("""
        SELECT i FROM InscriptionUniversitaire i
        JOIN FETCH i.etudiant e
        JOIN FETCH e.compte c
        JOIN FETCH i.filiere f
        JOIN FETCH i.anneeUniversitaire a
        WHERE f.id = :filiereId AND a.active = true
        ORDER BY c.nom ASC, c.prenom ASC
    """)
    Page<InscriptionUniversitaire> findActiveByFiliereId(@Param("filiereId") Long filiereId, Pageable pageable);
}
