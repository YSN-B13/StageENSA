package ma.ensa.stageensa.parameters;

import jakarta.validation.Valid;
import java.util.List;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/parameters")
@PreAuthorize("hasRole('COORDINATEUR')")
public class ParametreController {

    private final ParametreService parametreService;

    public ParametreController(ParametreService parametreService) {
        this.parametreService = parametreService;
    }

    @GetMapping
    public List<ParametreConfig> list() {
        return parametreService.listAll();
    }

    @PutMapping("/{cle}")
    public ParametreConfig update(
            @PathVariable String cle,
            @Valid @RequestBody ParametreService.UpdateParamRequest req,
            @AuthenticationPrincipal CustomUserDetails user) {
        return parametreService.update(cle, req, user.getCompteId());
    }
}
