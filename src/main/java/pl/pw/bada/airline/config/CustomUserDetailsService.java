package pl.pw.bada.airline.config;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pl.pw.bada.airline.model.Pasazer;
import pl.pw.bada.airline.model.Pracownik;
import pl.pw.bada.airline.repository.PasazerRepository;
import pl.pw.bada.airline.repository.PracownikRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final PasazerRepository pasazerRepository;
    private final PracownikRepository pracownikRepository;
    private final String adminPasswordHash;
    private final String staffPasswordHash;
    private final String financePasswordHash;
    private final String janDefaultPasswordHash;
    private final String crewDefaultPasswordHash;

    public CustomUserDetailsService(PasazerRepository pasazerRepository,
                                    PracownikRepository pracownikRepository,
                                    PasswordEncoder passwordEncoder) {
        this.pasazerRepository = pasazerRepository;
        this.pracownikRepository = pracownikRepository;
        this.adminPasswordHash = passwordEncoder.encode("admin");
        this.staffPasswordHash = passwordEncoder.encode("staff123");
        this.financePasswordHash = passwordEncoder.encode("finanse123");
        this.janDefaultPasswordHash = passwordEncoder.encode("pasazer123");
        this.crewDefaultPasswordHash = passwordEncoder.encode("zaloga123");
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String trimmed = username == null ? "" : username.trim();

        // Konto administratora
        if ("admin".equalsIgnoreCase(trimmed)) {
            return User.builder()
                    .username("admin")
                    .password(adminPasswordHash)
                    .roles("ADMIN")
                    .build();
        }

        // Konto obsługi klienta
        if ("staff".equalsIgnoreCase(trimmed) || "obsluga".equalsIgnoreCase(trimmed)) {
            return User.builder()
                    .username("staff")
                    .password(staffPasswordHash)
                    .roles("STAFF")
                    .build();
        }

        // Konto działu finansowego
        if ("finanse".equalsIgnoreCase(trimmed) || "finance".equalsIgnoreCase(trimmed)) {
            return User.builder()
                    .username("finanse")
                    .password(financePasswordHash)
                    .roles("FINANCE")
                    .build();
        }

        // Konto testowe z data.sql (szanuje zmianę hasła w bazie)
        if ("jan.kowalski@example.com".equalsIgnoreCase(trimmed)) {
            String janPassword = pasazerRepository.findByEmail(trimmed)
                    .map(Pasazer::getHaslo)
                    .filter(h -> h != null && !h.isBlank())
                    .orElse(janDefaultPasswordHash);
            return User.builder()
                    .username("jan.kowalski@example.com")
                    .password(janPassword)
                    .roles("PAX")
                    .build();
        }

        // Konta członków załogi (alias "crew"/"zaloga", PESEL lub numer licencji lotniczej)
        Pracownik pracownik = null;
        if ("crew".equalsIgnoreCase(trimmed) || "zaloga".equalsIgnoreCase(trimmed)) {
            pracownik = pracownikRepository.findByPesel("80051212345")
                    .orElseGet(() -> pracownikRepository.findAll().stream().findFirst().orElse(null));
        } else {
            pracownik = pracownikRepository.findByPesel(trimmed)
                    .or(() -> pracownikRepository.findByNrLicencjiLotniczejIgnoreCase(trimmed))
                    .orElse(null);
        }

        if (pracownik != null) {
            String principalId = null;
            if (pracownik.getPesel() != null && !pracownik.getPesel().isBlank()) {
                principalId = pracownik.getPesel().trim();
            } else if (pracownik.getNrLicencjiLotniczej() != null && !pracownik.getNrLicencjiLotniczej().isBlank()) {
                principalId = pracownik.getNrLicencjiLotniczej().trim().toUpperCase();
            }
            if (principalId != null) {
                return User.builder()
                        .username(principalId)
                        .password(crewDefaultPasswordHash)
                        .roles("CREW")
                        .build();
            }
        }

        // Konta pasażerów zapisane w bazie
        Pasazer pasazer = pasazerRepository.findByEmail(trimmed)
                .filter(p -> p.getHaslo() != null && !p.getHaslo().isBlank())
                .orElseThrow(() -> new UsernameNotFoundException("Nie znaleziono konta: " + username));

        return User.builder()
                .username(pasazer.getEmail())
                .password(pasazer.getHaslo())
                .roles("PAX")
                .build();
    }
}