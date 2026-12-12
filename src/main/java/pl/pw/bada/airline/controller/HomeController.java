package pl.pw.bada.airline.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pl.pw.bada.airline.repository.BiletRepository;
import pl.pw.bada.airline.repository.LotRepository;
import pl.pw.bada.airline.repository.PasazerRepository;
import pl.pw.bada.airline.model.Adres;
import pl.pw.bada.airline.model.Pasazer;

import java.time.LocalDate;

@Controller
public class HomeController {

    private final LotRepository lotRepository;
    private final BiletRepository biletRepository;
    private final PasazerRepository pasazerRepository;
    private final InMemoryUserDetailsManager userDetailsManager;
    private final PasswordEncoder passwordEncoder;

    public HomeController(LotRepository lotRepository,
                          BiletRepository biletRepository,
                          PasazerRepository pasazerRepository,
                          InMemoryUserDetailsManager userDetailsManager,
                          PasswordEncoder passwordEncoder) {
        this.lotRepository = lotRepository;
        this.biletRepository = biletRepository;
        this.pasazerRepository = pasazerRepository;
        this.userDetailsManager = userDetailsManager;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return isAdmin ? "redirect:/admin/panel" : "redirect:/pax/panel";
    }

    @GetMapping("/admin/panel")
    public String adminPanel(Model model) {
        model.addAttribute("loty", lotRepository.findAll());
        model.addAttribute("bilety", biletRepository.findAll());
        return "admin/panel";
    }

    @GetMapping("/pax/panel")
    public String paxPanel(Authentication auth, Model model) {
        String email = auth.getName();
        model.addAttribute("pasazer", pasazerRepository.findByEmail(email).orElse(null));
        model.addAttribute("mojeBilety", biletRepository.findByPasazerEmail(email));
        model.addAttribute("dostepneLoty", lotRepository.findAll());
        return "pax/panel";
    }

    @GetMapping("/error/403")
    public String accessDenied() {
        return "error/403";
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }

    @PostMapping("/register")
    public String processRegistration(@RequestParam String imie,
                                      @RequestParam String nazwisko,
                                      @RequestParam String email,
                                      @RequestParam String haslo,
                                      @RequestParam String numerDokumentu,
                                      @RequestParam String dataUrodzenia,
                                      @RequestParam(required = false) String nrTelefonu,
                                      @RequestParam String ulica,
                                      @RequestParam String numerDomu,
                                      @RequestParam String miasto,
                                      Model model) {
        LocalDate birthDate = LocalDate.parse(dataUrodzenia);
        if (birthDate.isAfter(LocalDate.now())) {
            model.addAttribute("error", "Data urodzenia nie może być z przyszłości.");
            return "register";
        }

        if (pasazerRepository.findByEmail(email).isPresent() || userDetailsManager.userExists(email)) {
            model.addAttribute("error", "Konto z podanym adresem e-mail już istnieje.");
            return "register";
        }

        try {
            Adres adres = new Adres();
            adres.setUlica(ulica);
            adres.setNumerDomu(numerDomu);
            adres.setMiasto(miasto);
            adres.setIdPoczty(1); // 00-001 Warszawa
            adres.setIdKraju(1);  // Polska

            Pasazer pasazer = new Pasazer();
            pasazer.setImie(imie);
            pasazer.setNazwisko(nazwisko);
            pasazer.setEmail(email);
            pasazer.setNumerDokumentu(numerDokumentu);
            pasazer.setDataUrodzenia(birthDate);
            String cleanPhone = (nrTelefonu != null && !nrTelefonu.isBlank())
                    ? nrTelefonu.replaceAll("\\s+", "").substring(0, Math.min(nrTelefonu.replaceAll("\\s+", "").length(), 15))
                    : null;
            pasazer.setNrTelefonu(cleanPhone);
            pasazer.setAdres(adres);

            pasazerRepository.save(pasazer);

            userDetailsManager.createUser(
                    User.builder()
                            .username(email)
                            .password(passwordEncoder.encode(haslo))
                            .roles("PAX")
                            .build()
            );

            return "redirect:/login?registered=true";
        } catch (Exception e) {
            model.addAttribute("error", "Nie udało się utworzyć konta (sprawdź, czy numer dokumentu nie jest już zajęty).");
            return "register";
        }
    }
}