package pl.pw.bada.airline.config;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pl.pw.bada.airline.model.Pasazer;
import pl.pw.bada.airline.repository.PasazerRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final PasazerRepository pasazerRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomUserDetailsService(PasazerRepository pasazerRepository, PasswordEncoder passwordEncoder) {
        this.pasazerRepository = pasazerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Konto administratora
        if ("admin".equalsIgnoreCase(username)) {
            return User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin"))
                    .roles("ADMIN")
                    .build();
        }

        // Konto testowe z data.sql
        if ("jan.kowalski@example.com".equalsIgnoreCase(username)) {
            return User.builder()
                    .username("jan.kowalski@example.com")
                    .password(passwordEncoder.encode("pasazer123"))
                    .roles("PAX")
                    .build();
        }

        // Konta pasażerów zapisane w bazie H2
        Pasazer pasazer = pasazerRepository.findByEmail(username)
                .filter(p -> p.getHaslo() != null && !p.getHaslo().isBlank())
                .orElseThrow(() -> new UsernameNotFoundException("Nie znaleziono konta: " + username));

        return User.builder()
                .username(pasazer.getEmail())
                .password(pasazer.getHaslo())
                .roles("PAX")
                .build();
    }
}