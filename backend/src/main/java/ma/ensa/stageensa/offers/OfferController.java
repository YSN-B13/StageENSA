package ma.ensa.stageensa.offers;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ma.ensa.stageensa.security.CustomUserDetails;

@RestController
@RequestMapping("/api/v1/offers")
public class OfferController {
    private final OfferService offers;

    public OfferController(OfferService offers) {
        this.offers = offers;
    }

    @GetMapping
    public Page<OfferDtos.View> list(@AuthenticationPrincipal CustomUserDetails user,
            @Valid @ModelAttribute OfferDtos.Filters filters, Pageable page) {
        return offers.list(user, filters, page);
    }

    @GetMapping("/{id}")
    public OfferDtos.View detail(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return offers.detail(id, user);
    }

    @GetMapping("/companies")
    public List<OfferDtos.Choice> catalogCompanies(@AuthenticationPrincipal CustomUserDetails user) {
        return offers.catalogCompanies(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ENTREPRISE')")
    public OfferDtos.View create(@RequestBody @Valid OfferDtos.Edit data, @AuthenticationPrincipal CustomUserDetails user) {
        return offers.create(user, data);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public OfferDtos.View update(@PathVariable Long id, @RequestBody @Valid OfferDtos.Edit data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return offers.update(id, user, data);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public OfferDtos.View submit(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return offers.submit(id, user);
    }

    @PostMapping("/{id}/correct")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public OfferDtos.View correct(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return offers.correct(id, user);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('COORDINATEUR')")
    public OfferDtos.View approve(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return offers.decide(id, user, null);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('COORDINATEUR')")
    public OfferDtos.View reject(@PathVariable Long id, @RequestBody @Valid OfferDtos.Motif data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return offers.decide(id, user, data.motif().strip());
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public OfferDtos.View close(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return offers.close(id, user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ENTREPRISE')")
    public void delete(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        offers.delete(id, user);
    }
}
