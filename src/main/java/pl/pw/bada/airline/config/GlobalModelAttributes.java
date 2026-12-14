package pl.pw.bada.airline.config;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pl.pw.bada.airline.repository.PracownikRepository;

@ControllerAdvice
public class GlobalModelAttributes {

    private final PracownikRepository pracownikRepository;

    public GlobalModelAttributes(PracownikRepository pracownikRepository) {
        this.pracownikRepository = pracownikRepository;
    }

    @ModelAttribute("navbarDisplayName")
    public String navbarDisplayName(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        boolean isCrew = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CREW".equals(a.getAuthority()));
        if (isCrew) {
            return pracownikRepository.findByPesel(auth.getName())
                    .or(() -> pracownikRepository.findByNrLicencjiLotniczejIgnoreCase(auth.getName()))
                    .map(p -> (p.getImie() + " " + p.getNazwisko()).trim())
                    .orElse(auth.getName());
        }
        return auth.getName();
    }
}
