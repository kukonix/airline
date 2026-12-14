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
    private final PasswordEncoder passwordEncoder;

    public CustomUserDetailsService(PasazerRepository pasazerRepository,
                                    PracownikRepository pracownikRepository,
                                    PasswordEncoder passwordEncoder) {
        this.pasazerRepository = pasazerRepository;
        this.pracownikRepository = pracownikRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String trimmed = username == null ? "" : username.trim();

        // Konto administratora
        if ("admin".equalsIgnoreCase(trimmed)) {
            return User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin"))
                    .roles("ADMIN")
                    .build();
        }

        // Konto testowe z data.sql
        if ("jan.kowalski@example.com".equalsIgnoreCase(trimmed)) {
            return User.builder()
                    .username("jan.kowalski@example.com")
                    .password(passwordEncoder.encode("pasazer123"))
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
                        .password(passwordEncoder.encode("zaloga123"))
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