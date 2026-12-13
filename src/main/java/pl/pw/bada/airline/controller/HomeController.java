package pl.pw.bada.airline.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import pl.pw.bada.airline.model.*;
import pl.pw.bada.airline.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/*TODO:
1. Naprawic przeglady techniczne bo nie da sie zdjac samolotu z przegladu
bo dalej sie pokazuje jako w trakcje mimo zmiany statusu na A
2. Stestować te wszystkie funkjce m in
- dodawanie cyklicznych lotow jak to wyglada
- filtrowanie lotow z poziomu admina i pasazera
- stestować blokowanie zbyt krótkiego zasięgu
- sprawdzić jak działa walidacja dodawania samolotow do tras, typu czy blokuje
mozliwosc wykonywania dwoch roznych lotow w tym samym czasie przez ta sama maszyne
- sprawdzic jak działa edycja konta i rezerawacji pasażera jesli jest zrobione wogole
3. zrobic panel dla członkow załogi
4. poprawić css w kafelku 5 w panelu admina
5. jakos lepiej wymysleć przypisania do załog
6. ogarnac przesiadki
 ewenrualnie: zrobic jeszcze panel "finansowy" wydatki, przychody linii
 ewentualnie: zrobic cos takiego ze jak samolot leci np WAW-KRK i robimy ten lot
 to żeby też jakos szybko można było zrobic powrotny lot do bazy WAW, typu po prostu wpisać
 planowany czas przerwy w KRK i wtedy od razu samogenerujący się powrót tym samym samolotem
 */

@Controller
public class HomeController {

    private final LotRepository lotRepository;
    private final LotniskoRepository lotniskoRepository;
    private final KlasaPodrozyRepository klasaPodrozyRepository;
    private final BiletRepository biletRepository;
    private final PasazerRepository pasazerRepository;
    private final PasswordEncoder passwordEncoder;
    private final KonfiguracjaMiejscRepository konfiguracjaMiejscRepository;

    public HomeController(LotRepository lotRepository,
                          LotniskoRepository lotniskoRepository,
                          KlasaPodrozyRepository klasaPodrozyRepository,
                          BiletRepository biletRepository,
                          PasazerRepository pasazerRepository,
                          PasswordEncoder passwordEncoder,
                          KonfiguracjaMiejscRepository konfiguracjaMiejscRepository) {
        this.lotRepository = lotRepository;
        this.lotniskoRepository = lotniskoRepository;
        this.klasaPodrozyRepository = klasaPodrozyRepository;
        this.biletRepository = biletRepository;
        this.pasazerRepository = pasazerRepository;
        this.passwordEncoder = passwordEncoder;
        this.konfiguracjaMiejscRepository = konfiguracjaMiejscRepository;
    }

    private void dodajDaneWyszukiwarki(Integer odlotId, Integer przylotId, String data, Model model) {
        LocalDateTime dataOd = null;
        LocalDateTime dataDo = null;
        if (data != null && !data.isBlank()) {
            LocalDate parsed = LocalDate.parse(data);
            dataOd = parsed.atStartOfDay();
            dataDo = parsed.plusDays(1).atStartOfDay();
        }
        model.addAttribute("lotniska", lotniskoRepository.findAll());
        model.addAttribute("wynikiLotow", lotRepository.szukajLotow(odlotId, przylotId, dataOd, dataDo));
        model.addAttribute("wybranyOdlot", odlotId);
        model.addAttribute("wybranyPrzylot", przylotId);
        model.addAttribute("wybranaData", data);
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) Integer odlotId,
                       @RequestParam(required = false) Integer przylotId,
                       @RequestParam(required = false) String data,
                       Model model) {
        dodajDaneWyszukiwarki(odlotId, przylotId, data, model);
        return "index";
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return isAdmin ? "redirect:/admin/panel" : "redirect:/pax/panel";
    }

    @GetMapping("/pax/panel")
    public String paxPanel(@RequestParam(required = false) Integer odlotId,
                           @RequestParam(required = false) Integer przylotId,
                           @RequestParam(required = false) String data,
                           Authentication auth,
                           Model model) {
        String email = auth.getName();
        model.addAttribute("pasazer", pasazerRepository.findByEmail(email).orElse(null));
        model.addAttribute("mojeBilety", biletRepository.findByPasazerEmail(email));
        dodajDaneWyszukiwarki(odlotId, przylotId, data, model);
        return "pax/panel";
    }

    @GetMapping("/register")
    public String register() { return "register"; }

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

        if (pasazerRepository.findByEmail(email).isPresent()) {
            model.addAttribute("error", "Konto z podanym adresem e-mail już istnieje.");
            return "register";
        }

        try {
            Adres adres = new Adres();
            adres.setUlica(ulica);
            adres.setNumerDomu(numerDomu);
            adres.setMiasto(miasto);
            adres.setIdPoczty(1);
            adres.setIdKraju(1);

            String cleanPhone = (nrTelefonu != null && !nrTelefonu.isBlank())
                    ? nrTelefonu.replaceAll("\\s+", "").substring(0, Math.min(nrTelefonu.replaceAll("\\s+", "").length(), 15))
                    : null;

            Pasazer pasazer = new Pasazer();
            pasazer.setImie(imie);
            pasazer.setNazwisko(nazwisko);
            pasazer.setEmail(email);
            pasazer.setHaslo(passwordEncoder.encode(haslo));
            pasazer.setNumerDokumentu(numerDokumentu);
            pasazer.setDataUrodzenia(birthDate);
            pasazer.setNrTelefonu(cleanPhone);
            pasazer.setAdres(adres);

            pasazerRepository.save(pasazer);
            return "redirect:/login?registered=true";
        } catch (Exception e) {
            model.addAttribute("error", "Nie udało się utworzyć konta (sprawdź unikalność numeru dokumentu).");
            return "register";
        }
    }

    // --- REZERWACJA I ZAKUP BILETU (DLA ZALOGOWANYCH ORAZ GOŚCI BEZ KONTA) ---

    @GetMapping("/rezerwacja/{lotId}")
    public String formularzRezerwacji(@PathVariable Integer lotId, Authentication auth, Model model) {
        Lot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono lotu"));

        List<String> zajeteMiejsca = biletRepository.findByLotId(lotId).stream()
                .map(Bilet::getNrMiejsca)
                .collect(Collectors.toList());

        Pasazer zalogowany = (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal()))
                ? pasazerRepository.findByEmail(auth.getName()).orElse(null)
                : null;

        model.addAttribute("lot", lot);
        model.addAttribute("klasy", klasaPodrozyRepository.findAll());
        model.addAttribute("zajeteMiejsca", zajeteMiejsca);
        model.addAttribute("kabina", zbudujMapeKabiny(lot.getSamolot().getTypSamolotu()));
        model.addAttribute("zalogowanyPasazer", zalogowany);
        return "rezerwacja";
    }

    @PostMapping("/rezerwacja/{lotId}")
    public String kupBilet(@PathVariable Integer lotId,
                           @RequestParam Integer klasaId,
                           @RequestParam String nrMiejsca,
                           @RequestParam(required = false) String imie,
                           @RequestParam(required = false) String nazwisko,
                           @RequestParam(required = false) String email,
                           @RequestParam(required = false) String numerDokumentu,
                           @RequestParam(required = false) String dataUrodzenia,
                           @RequestParam(required = false) String nrTelefonu,
                           Authentication auth,
                           Model model) {
        Lot lot = lotRepository.findById(lotId).orElseThrow();
        String miejsceUpper = nrMiejsca.trim().toUpperCase();

        List<RzadMiejsc> kabina = zbudujMapeKabiny(lot.getSamolot().getTypSamolotu());
        RzadMiejsc dopasowanyRzad = kabina.stream()
                .filter(r -> r.lewaStrona().contains(miejsceUpper) || r.prawaStrona().contains(miejsceUpper))
                .findFirst()
                .orElse(null);

        if (dopasowanyRzad == null) {
            model.addAttribute("error", "Miejsce " + miejsceUpper + " nie istnieje w samolocie " + lot.getSamolot().getTypSamolotu().getProducent() + " " + lot.getSamolot().getTypSamolotu().getModel() + ".");
            return formularzRezerwacji(lotId, auth, model);
        }

        if (!dopasowanyRzad.klasaId().equals(klasaId)) {
            model.addAttribute("error", "Miejsce " + miejsceUpper + " należy do strefy " + dopasowanyRzad.klasaNazwa() + ". Wybierz fotel z odpowiedniej strefy lub zmień klasę podróży.");
            return formularzRezerwacji(lotId, auth, model);
        }

        if (biletRepository.existsByLotIdAndNrMiejsca(lotId, miejsceUpper)) {
            model.addAttribute("error", "Miejsce " + miejsceUpper + " jest już zajęte w tym locie. Wybierz inny fotel.");
            return formularzRezerwacji(lotId, auth, model);
        }

        Pasazer pasazer;
        boolean czyZalogowany = auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal());

        if (czyZalogowany) {
            pasazer = pasazerRepository.findByEmail(auth.getName()).orElseThrow();
        } else {
            pasazer = pasazerRepository.findByEmail(email).orElseGet(() -> {
                Adres adresGoscia = new Adres();
                adresGoscia.setUlica("Rezerwacja online");
                adresGoscia.setNumerDomu("1");
                adresGoscia.setMiasto("Warszawa");
                adresGoscia.setIdPoczty(1);
                adresGoscia.setIdKraju(1);

                Pasazer nowyGosc = new Pasazer();
                nowyGosc.setImie(imie);
                nowyGosc.setNazwisko(nazwisko);
                nowyGosc.setEmail(email);
                nowyGosc.setNumerDokumentu(numerDokumentu);
                nowyGosc.setDataUrodzenia(LocalDate.parse(dataUrodzenia));
                nowyGosc.setNrTelefonu(nrTelefonu);
                nowyGosc.setAdres(adresGoscia);
                return pasazerRepository.save(nowyGosc);
            });
        }

        KlasaPodrozy klasa = klasaPodrozyRepository.findById(klasaId).orElseThrow();
        double base = 350.0 + lot.getTrasa().getDystansKm() * 0.30;
        if ("Business".equalsIgnoreCase(klasa.getNazwa())) {
            base *= 2.2;
        }

        Bilet bilet = new Bilet();
        bilet.setLot(lot);
        bilet.setPasazer(pasazer);
        bilet.setKlasaPodrozy(klasa);
        bilet.setNrMiejsca(miejsceUpper);
        bilet.setCena(BigDecimal.valueOf(Math.round(base * 100.0) / 100.0));
        bilet.setDataZakupu(LocalDate.now());

        Bilet zapisany = biletRepository.save(bilet);

        if (czyZalogowany) {
            return "redirect:/pax/panel?kupiono=" + zapisany.getId();
        }
        return "redirect:/?kupionoBilet=" + zapisany.getId() + "&lot=" + lot.getNumerLotu() + "&miejsce=" + miejsceUpper;
    }    public record RzadMiejsc(int numerRzedu, String klasaNazwa, Integer klasaId, List<String> lewaStrona, List<String> prawaStrona) {}

    private List<RzadMiejsc> zbudujMapeKabiny(TypSamolotu typ) {
        List<KonfiguracjaMiejsc> konfigi = konfiguracjaMiejscRepository.findByIdTypu(typ.getId());
        int miejscaBusiness = konfigi.stream().filter(k -> k.getIdKlasy() == 2).mapToInt(KonfiguracjaMiejsc::getLiczbaMiejsc).findFirst().orElse(12);
        int miejscaEconomy = konfigi.stream().filter(k -> k.getIdKlasy() == 1).mapToInt(KonfiguracjaMiejsc::getLiczbaMiejsc).findFirst().orElse(100);

        // Embraer (i mniejsze regionalne) -> układ 2-2 (A B | C D), Boeing/Airbus -> układ 3-3 (A B C | D E F)
        boolean szerokokatlub3x3 = typ.getModel().contains("737") || typ.getModel().contains("320") || typ.getModel().contains("321");
        List<String> lewaKolumny = szerokokatlub3x3 ? List.of("A", "B", "C") : List.of("A", "B");
        List<String> prawaKolumny = szerokokatlub3x3 ? List.of("D", "E", "F") : List.of("C", "D");
        int miejscWRzedzie = lewaKolumny.size() + prawaKolumny.size();

        int rzedyBusiness = (int) Math.ceil((double) miejscaBusiness / miejscWRzedzie);
        int rzedyEconomy = (int) Math.ceil((double) miejscaEconomy / miejscWRzedzie);

        List<RzadMiejsc> kabina = new java.util.ArrayList<>();
        int nrRzedu = 1;
        for (int i = 0; i < rzedyBusiness; i++, nrRzedu++) {
            String prefix = String.format("%02d", nrRzedu);
            kabina.add(new RzadMiejsc(
                    nrRzedu, "Business", 2,
                    lewaKolumny.stream().map(c -> prefix + c).toList(),
                    prawaKolumny.stream().map(c -> prefix + c).toList()
            ));
        }
        for (int i = 0; i < rzedyEconomy; i++, nrRzedu++) {
            String prefix = String.format("%02d", nrRzedu);
            kabina.add(new RzadMiejsc(
                    nrRzedu, "Economy", 1,
                    lewaKolumny.stream().map(c -> prefix + c).toList(),
                    prawaKolumny.stream().map(c -> prefix + c).toList()
            ));
        }
        return kabina;
    }

    @GetMapping("/error/403")
    public String accessDenied() { return "error/403"; }
}