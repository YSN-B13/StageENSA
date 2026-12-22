package ma.ensa.stageensa.referentials;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/referentials")
public class ReferentialController {

    private final ReferentialService referentialService;

    public ReferentialController(ReferentialService referentialService) {
        this.referentialService = referentialService;
    }

    @GetMapping("/filieres")
    public List<ReferentialService.FiliereDto> filieres() {
        return referentialService.listActiveFilieres();
    }

    @GetMapping("/academic-years")
    public List<ReferentialService.AnneeDto> academicYears() {
        return referentialService.listAcademicYears();
    }

    @GetMapping("/competences")
    public List<ReferentialService.CompetenceDto> competences() {
        return referentialService.listCompetences();
    }
}
