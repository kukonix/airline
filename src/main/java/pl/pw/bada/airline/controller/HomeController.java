package pl.pw.bada.airline.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.pw.bada.airline.model.*;
import pl.pw.bada.airline.repository.*;
import pl.pw.bada.airline.service.AirlineLogicService;
import pl.pw.bada.airline.service.AirlineLogicService.PolaczenieZPrzesiadka;
import pl.pw.bada.airline.service.AirlineLogicService.RzadMiejsc;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    private final LotRepository lotRepository;
    private final LotniskoRepository lotniskoRepository;
    private final KlasaPodrozyRepository klasaPodrozyRepository;
    private final BiletRepository biletRepository;
    private final PasazerRepository pasazerRepository;
    private final KrajRepository krajRepository;
    private final PasswordEncoder passwordEncoder;
    private final AirlineLogicService airlineLogicService;

    public HomeController(LotRepository lotRepository,
                          LotniskoRepository lotniskoRepository,
                          KlasaPodrozyRepository klasaPodrozyRepository,
                          BiletRepository biletRepository,
                          PasazerRepository pasazerRepository,
                          KrajRepository krajRepository,
                          PasswordEncoder passwordEncoder,
                          AirlineLogicService airlineLogicService) {
        this.lotRepository = lotRepository;
        this.lotniskoRepository = lotniskoRepository;
        this.klasaPodrozyRepository = klasaPodrozyRepository;
        this.biletRepository = biletRepository;
        this.pasazerRepository = pasazerRepository;
        this.krajRepository = krajRepository;
        this.passwordEncoder = passwordEncoder;
        this.airlineLogicService = airlineLogicService;
    }

    private void dodajStawkiTaryfowe(Model model) {
        Cennik cennik = airlineLogicService.pobierzCennik();
        model.addAttribute("stawkaBazowa", cennik.getStawkaBazowa());
        model.addAttribute("stawkaZaKm", cennik.getStawkaZaKm());
        model.addAttribute("mnoznikBusiness", cennik.getMnoznikBusiness());
    }

    private void dodajDaneWyszukiwarki(Integer odlotId, Integer przylotId, String data, boolean przesiadki, Model model) {
        LocalDate parsedDate = null;
        LocalDateTime dataOd = null;
        LocalDateTime dataDo = null;
        if (data != null && !data.isBlank()) {
            parsedDate = LocalDate.parse(data);
            dataOd = parsedDate.atStartOfDay();
            dataDo = parsedDate.plusDays(1).atStartOfDay();
        }
        List<PolaczenieZPrzesiadka> polaczeniaZPrzesiadka = (przesiadki && odlotId != null && przylotId != null && !odlotId.equals(przylotId))
                ? airlineLogicService.szukajPolaczenZPrzesiadka(odlotId, przylotId, parsedDate, lotRepository.findAll())
                : List.of();

        model.addAttribute("lotniska", lotniskoRepository.findAll());
        model.addAttribute("wynikiLotow", lotRepository.szukajLotow(odlotId, przylotId, dataOd, dataDo));
        model.addAttribute("polaczeniaZPrzesiadka", polaczeniaZPrzesiadka);
        model.addAttribute("wybranyOdlot", odlotId);
        model.addAttribute("wybranyPrzylot", przylotId);
        model.addAttribute("wybranaData", data);
        model.addAttribute("uwzglednijPrzesiadki", przesiadki);
        dodajStawkiTaryfowe(model);
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) Integer odlotId,
                       @RequestParam(required = false) Integer przylotId,
                       @RequestParam(required = false) String data,
                       @RequestParam(defaultValue = "true") boolean przesiadki,
                       Model model) {
        dodajDaneWyszukiwarki(odlotId, przylotId, data, przesiadki, model);
        return "index";
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth) {
        boolean isBackoffice = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_STAFF")
                        || a.getAuthority().equals("ROLE_FINANCE"));
        if (isBackoffice) {
            return "redirect:/admin/panel";
        }
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CREW"))) {
            return "redirect:/crew/panel";
        }
        return "redirect:/pax/panel";
    }

    @GetMapping("/pax/panel")
    public String paxPanel(@RequestParam(required = false) Integer odlotId,
                           @RequestParam(required = false) Integer przylotId,
                           @RequestParam(required = false) String data,
                           @RequestParam(defaultValue = "true") boolean przesiadki,
                           Authentication auth,
                           Model model) {
        String email = auth.getName();
        model.addAttribute("pasazer", pasazerRepository.findByEmail(email).orElse(null));
        model.addAttribute("mojeBilety", biletRepository.findByPasazerEmail(email));
        model.addAttribute("kraje", krajRepository.findAll());
        dodajDaneWyszukiwarki(odlotId, przylotId, data, przesiadki, model);
        return "pax/panel";
    }

    @PostMapping("/pax/profil")
    public String edytujProfilPasazera(@RequestParam String imie,
                                       @RequestParam String nazwisko,
                                       @RequestParam String numerDokumentu,
                                       @RequestParam String dataUrodzenia,
                                       @RequestParam(required = false) String nrTelefonu,
                                       @RequestParam String ulica,
                                       @RequestParam String numerDomu,
                                       @RequestParam(required = false) String numerMieszkania,
                                       @RequestParam String miasto,
                                       @RequestParam(required = false) String kodPocztowy,
                                       @RequestParam(required = false) Integer krajId,
                                       @RequestParam(required = false) String noweHaslo,
                                       Authentication auth,
                                       RedirectAttributes ra) {
        Pasazer pasazer = pasazerRepository.findByEmail(auth.getName()).orElse(null);
        if (pasazer == null) {
            ra.addFlashAttribute("error", "Nie znaleziono profilu pasażera w bazie.");
            return "redirect:/pax/panel";
        }

        LocalDate birthDate = LocalDate.parse(dataUrodzenia);
        if (birthDate.isAfter(LocalDate.now())) {
            ra.addFlashAttribute("error", "Data urodzenia nie może być z przyszłości.");
            return "redirect:/pax/panel";
        }

        if (noweHaslo != null && !noweHaslo.isBlank() && noweHaslo.trim().length() < 4) {
            ra.addFlashAttribute("error", "Nowe hasło musi mieć co najmniej 4 znaki.");
            return "redirect:/pax/panel";
        }

        try {
            String cleanPhone = (nrTelefonu != null && !nrTelefonu.isBlank())
                    ? nrTelefonu.replaceAll("\\s+", "").substring(0, Math.min(nrTelefonu.replaceAll("\\s+", "").length(), 15))
                    : null;

            pasazer.setImie(imie.trim());
            pasazer.setNazwisko(nazwisko.trim());
            pasazer.setNumerDokumentu(numerDokumentu.trim());
            pasazer.setDataUrodzenia(birthDate);
            pasazer.setNrTelefonu(cleanPhone);

            if (noweHaslo != null && !noweHaslo.isBlank()) {
                pasazer.setHaslo(passwordEncoder.encode(noweHaslo));
            }

            Adres adres = pasazer.getAdres();
            if (adres == null) {
                adres = new Adres();
                adres.setIdPoczty(1);
                adres.setIdKraju(1);
                pasazer.setAdres(adres);
            }
            adres.setUlica(ulica.trim());
            adres.setNumerDomu(numerDomu.trim());
            adres.setNumerMieszkania(numerMieszkania != null && !numerMieszkania.isBlank() ? numerMieszkania.trim() : null);
            adres.setMiasto(miasto.trim());
            adres.setIdPoczty(airlineLogicService.rozwiazLubUtworzPoczte(kodPocztowy, miasto, adres.getIdPoczty()));
            adres.setIdKraju(airlineLogicService.rozwiazKrajId(krajId, adres.getIdKraju()));

            pasazerRepository.save(pasazer);
            ra.addFlashAttribute("success", "Twoje dane osobowe i adresowe zostały zaktualizowane.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Nie udało się zapisać zmian (sprawdź unikalność numeru dokumentu).");
        }
        return "redirect:/pax/panel";
    }

    @GetMapping("/pax/bilet/{id}/edytuj")
    public String formularzEdycjiBiletu(@PathVariable Integer id,
                                        Authentication auth,
                                        RedirectAttributes ra,
                                        Model model) {
        Bilet bilet = biletRepository.findById(id).orElse(null);
        if (bilet == null || bilet.getPasazer() == null || !bilet.getPasazer().getEmail().equalsIgnoreCase(auth.getName())) {
            ra.addFlashAttribute("error", "Nie masz uprawnień do edycji tego biletu.");
            return "redirect:/pax/panel";
        }

        String status = bilet.getLot().getStatusLotu();
        if ("L".equalsIgnoreCase(status) || "T".equalsIgnoreCase(status) || "O".equalsIgnoreCase(status)) {
            ra.addFlashAttribute("error", "Nie można zmienić miejsca ani klasy dla lotu w trakcie, zakończonego lub odwołanego.");
            return "redirect:/pax/panel";
        }

        Lot lot = bilet.getLot();
        List<String> zajeteMiejsca = biletRepository.findByLotId(lot.getId()).stream()
                .filter(b -> !b.getId().equals(id))
                .map(Bilet::getNrMiejsca)
                .collect(Collectors.toList());

        model.addAttribute("bilet", bilet);
        model.addAttribute("lot", lot);
        model.addAttribute("klasy", klasaPodrozyRepository.findAll());
        model.addAttribute("zajeteMiejsca", zajeteMiejsca);
        model.addAttribute("kabina", airlineLogicService.zbudujMapeKabiny(lot.getSamolot().getTypSamolotu()));
        dodajStawkiTaryfowe(model);
        return "pax/edytuj-bilet";
    }

    @PostMapping("/pax/bilet/{id}/edytuj")
    public String zapiszEdycjeBiletu(@PathVariable Integer id,
                                     @RequestParam Integer klasaId,
                                     @RequestParam String nrMiejsca,
                                     Authentication auth,
                                     RedirectAttributes ra,
                                     Model model) {
        Bilet bilet = biletRepository.findById(id).orElse(null);
        if (bilet == null || bilet.getPasazer() == null || !bilet.getPasazer().getEmail().equalsIgnoreCase(auth.getName())) {
            ra.addFlashAttribute("error", "Nie masz uprawnień do edycji tego biletu.");
            return "redirect:/pax/panel";
        }

        Lot lot = bilet.getLot();
        if ("L".equalsIgnoreCase(lot.getStatusLotu()) || "T".equalsIgnoreCase(lot.getStatusLotu()) || "O".equalsIgnoreCase(lot.getStatusLotu())) {
            ra.addFlashAttribute("error", "Nie można edytować biletu na lot w trakcie, zakończony lub odwołany.");
            return "redirect:/pax/panel";
        }

        String miejsceUpper = nrMiejsca.trim().toUpperCase();
        String bladMiejsca = walidujWyborMiejsca(lot, klasaId, miejsceUpper, id);
        if (bladMiejsca != null) {
            model.addAttribute("error", bladMiejsca);
            model.addAttribute("bilet", bilet);
            model.addAttribute("lot", lot);
            model.addAttribute("klasy", klasaPodrozyRepository.findAll());
            model.addAttribute("zajeteMiejsca", biletRepository.findByLotId(lot.getId()).stream()
                    .filter(b -> !b.getId().equals(id))
                    .map(Bilet::getNrMiejsca)
                    .collect(Collectors.toList()));
            model.addAttribute("kabina", airlineLogicService.zbudujMapeKabiny(lot.getSamolot().getTypSamolotu()));
            dodajStawkiTaryfowe(model);
            return "pax/edytuj-bilet";
        }

        KlasaPodrozy klasa = klasaPodrozyRepository.findById(klasaId).orElseThrow();
        bilet.setKlasaPodrozy(klasa);
        bilet.setNrMiejsca(miejsceUpper);
        bilet.setCena(airlineLogicService.obliczCeneBiletu(lot.getTrasa().getDystansKm(), klasa.getNazwa()));
        biletRepository.save(bilet);

        ra.addFlashAttribute("success", "Zaktualizowano rezerwację #" + id + " na lot " + lot.getNumerLotu()
                + " (miejsce " + miejsceUpper + ", klasa " + klasa.getNazwa() + ").");
        return "redirect:/pax/panel";
    }

    @PostMapping("/pax/bilet/{id}/anuluj")
    public String anulujBiletPasazera(@PathVariable Integer id, Authentication auth, RedirectAttributes ra) {
        Bilet bilet = biletRepository.findById(id).orElse(null);
        if (bilet == null || bilet.getPasazer() == null || !bilet.getPasazer().getEmail().equalsIgnoreCase(auth.getName())) {
            ra.addFlashAttribute("error", "Nie masz uprawnień do anulowania tego biletu.");
            return "redirect:/pax/panel";
        }
        if ("L".equalsIgnoreCase(bilet.getLot().getStatusLotu()) || "T".equalsIgnoreCase(bilet.getLot().getStatusLotu())) {
            ra.addFlashAttribute("error", "Nie można anulować biletu na lot w trakcie lub zakończony.");
            return "redirect:/pax/panel";
        }

        biletRepository.deleteById(id);
        ra.addFlashAttribute("success", "Bilet #" + id + " został anulowany.");
        return "redirect:/pax/panel";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("kraje", krajRepository.findAll());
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
                                      @RequestParam(required = false) String kodPocztowy,
                                      @RequestParam(defaultValue = "1") Integer krajId,
                                      Model model) {
        LocalDate birthDate = LocalDate.parse(dataUrodzenia);
        if (birthDate.isAfter(LocalDate.now())) {
            model.addAttribute("error", "Data urodzenia nie może być z przyszłości.");
            model.addAttribute("kraje", krajRepository.findAll());
            return "register";
        }

        if (pasazerRepository.findByEmail(email).isPresent()) {
            model.addAttribute("error", "Konto z podanym adresem e-mail już istnieje.");
            model.addAttribute("kraje", krajRepository.findAll());
            return "register";
        }

        try {
            Adres adres = new Adres();
            adres.setUlica(ulica);
            adres.setNumerDomu(numerDomu);
            adres.setMiasto(miasto);
            adres.setIdPoczty(airlineLogicService.rozwiazLubUtworzPoczte(kodPocztowy, miasto, 1));
            adres.setIdKraju(airlineLogicService.rozwiazKrajId(krajId, 1));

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
            model.addAttribute("kraje", krajRepository.findAll());
            return "register";
        }
    }

    // --- REZERWACJA I ZAKUP BILETU (DLA ZALOGOWANYCH ORAZ GOŚCI BEZ KONTA) ---

    @GetMapping("/rezerwacja/{lotId}")
    public String formularzRezerwacji(@PathVariable Integer lotId, Authentication auth, RedirectAttributes ra, Model model) {
        Lot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono lotu"));

        if (!airlineLogicService.czyLotDostepnyDoSprzedazy(lot)) {
            ra.addFlashAttribute("error", "Sprzedaż biletów na lot " + lot.getNumerLotu() + " jest niedostępna.");
            return czyZalogowanyPasazer(auth) ? "redirect:/pax/panel" : "redirect:/";
        }

        przygotujModelRezerwacji(lot, auth, model);
        return "rezerwacja";
    }

    private void przygotujModelRezerwacji(Lot lot, Authentication auth, Model model) {
        List<String> zajeteMiejsca = biletRepository.findByLotId(lot.getId()).stream()
                .map(Bilet::getNrMiejsca)
                .collect(Collectors.toList());

        model.addAttribute("lot", lot);
        model.addAttribute("klasy", klasaPodrozyRepository.findAll());
        model.addAttribute("zajeteMiejsca", zajeteMiejsca);
        model.addAttribute("kabina", airlineLogicService.zbudujMapeKabiny(lot.getSamolot().getTypSamolotu()));
        model.addAttribute("zalogowanyPasazer", pobierzZalogowanegoPasazera(auth));
        dodajStawkiTaryfowe(model);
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
                           RedirectAttributes ra,
                           Model model) {
        Lot lot = lotRepository.findById(lotId).orElseThrow();
        if (!airlineLogicService.czyLotDostepnyDoSprzedazy(lot)) {
            ra.addFlashAttribute("error", "Sprzedaż biletów na lot " + lot.getNumerLotu() + " jest niedostępna.");
            return czyZalogowanyPasazer(auth) ? "redirect:/pax/panel" : "redirect:/";
        }

        String miejsceUpper = nrMiejsca.trim().toUpperCase();

        String bladMiejsca = walidujWyborMiejsca(lot, klasaId, miejsceUpper, null);
        if (bladMiejsca != null) {
            model.addAttribute("error", bladMiejsca);
            przygotujModelRezerwacji(lot, auth, model);
            return "rezerwacja";
        }

        boolean czyZalogowany = czyZalogowanyPasazer(auth);
        String bladGoscia = czyZalogowany ? null : walidujDaneGoscia(imie, nazwisko, email, numerDokumentu, dataUrodzenia);
        if (bladGoscia != null) {
            model.addAttribute("error", bladGoscia);
            przygotujModelRezerwacji(lot, auth, model);
            return "rezerwacja";
        }

        Bilet zapisany;
        try {
            Pasazer pasazer = rozwiazPasazera(czyZalogowany, auth, imie, nazwisko, email, numerDokumentu, dataUrodzenia, nrTelefonu);
            KlasaPodrozy klasa = klasaPodrozyRepository.findById(klasaId).orElseThrow();

            Bilet bilet = new Bilet();
            bilet.setLot(lot);
            bilet.setPasazer(pasazer);
            bilet.setKlasaPodrozy(klasa);
            bilet.setNrMiejsca(miejsceUpper);
            bilet.setCena(airlineLogicService.obliczCeneBiletu(lot.getTrasa().getDystansKm(), klasa.getNazwa()));
            bilet.setDataZakupu(LocalDate.now());

            zapisany = biletRepository.save(bilet);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Nie udało się zapisać rezerwacji (sprawdź unikalność numeru dokumentu oraz czy miejsce jest nadal wolne).");
            przygotujModelRezerwacji(lot, auth, model);
            return "rezerwacja";
        }

        if (czyZalogowany) {
            return "redirect:/pax/panel?kupiono=" + zapisany.getId();
        }
        return "redirect:/?kupionoBilet=" + zapisany.getId() + "&lot=" + lot.getNumerLotu() + "&miejsce=" + miejsceUpper;
    }

    // --- REZERWACJA POŁĄCZENIA Z PRZESIADKĄ (2 ODCINKI) ---

    @GetMapping("/rezerwacja/przesiadka")
    public String formularzPrzesiadki(@RequestParam Integer lot1Id,
                                      @RequestParam Integer lot2Id,
                                      Authentication auth,
                                      RedirectAttributes ra,
                                      Model model) {
        Lot lot1 = lotRepository.findById(lot1Id).orElse(null);
        Lot lot2 = lotRepository.findById(lot2Id).orElse(null);
        if (!airlineLogicService.czyPoprawnaPrzesiadka(lot1, lot2)) {
            ra.addFlashAttribute("error", "Wybrane połączenie z przesiadką nie jest już dostępne lub ma nieprawidłowy czas przesiadki.");
            return "redirect:/";
        }

        przygotujModelPrzesiadki(lot1, lot2, auth, model);
        return "rezerwacja-przesiadka";
    }

    @Transactional
    @PostMapping("/rezerwacja/przesiadka")
    public String kupBiletZPrzesiadka(@RequestParam Integer lot1Id,
                                      @RequestParam Integer lot2Id,
                                      @RequestParam Integer klasa1Id,
                                      @RequestParam String nrMiejsca1,
                                      @RequestParam Integer klasa2Id,
                                      @RequestParam String nrMiejsca2,
                                      @RequestParam(required = false) String imie,
                                      @RequestParam(required = false) String nazwisko,
                                      @RequestParam(required = false) String email,
                                      @RequestParam(required = false) String numerDokumentu,
                                      @RequestParam(required = false) String dataUrodzenia,
                                      @RequestParam(required = false) String nrTelefonu,
                                      Authentication auth,
                                      RedirectAttributes ra,
                                      Model model) {
        Lot lot1 = lotRepository.findById(lot1Id).orElse(null);
        Lot lot2 = lotRepository.findById(lot2Id).orElse(null);
        if (!airlineLogicService.czyPoprawnaPrzesiadka(lot1, lot2)) {
            ra.addFlashAttribute("error", "Wybrane połączenie z przesiadką nie jest prawidłowe.");
            return "redirect:/";
        }

        String m1 = nrMiejsca1.trim().toUpperCase();
        String m2 = nrMiejsca2.trim().toUpperCase();

        String blad1 = walidujWyborMiejsca(lot1, klasa1Id, m1, null);
        if (blad1 != null) {
            model.addAttribute("error", "Odcinek 1 (" + lot1.getNumerLotu() + "): " + blad1);
            przygotujModelPrzesiadki(lot1, lot2, auth, model);
            return "rezerwacja-przesiadka";
        }

        String blad2 = walidujWyborMiejsca(lot2, klasa2Id, m2, null);
        if (blad2 != null) {
            model.addAttribute("error", "Odcinek 2 (" + lot2.getNumerLotu() + "): " + blad2);
            przygotujModelPrzesiadki(lot1, lot2, auth, model);
            return "rezerwacja-przesiadka";
        }

        boolean czyZalogowany = czyZalogowanyPasazer(auth);
        String bladGoscia = czyZalogowany ? null : walidujDaneGoscia(imie, nazwisko, email, numerDokumentu, dataUrodzenia);
        if (bladGoscia != null) {
            model.addAttribute("error", bladGoscia);
            przygotujModelPrzesiadki(lot1, lot2, auth, model);
            return "rezerwacja-przesiadka";
        }

        try {
            Pasazer pasazer = rozwiazPasazera(czyZalogowany, auth, imie, nazwisko, email, numerDokumentu, dataUrodzenia, nrTelefonu);

            KlasaPodrozy klasa1 = klasaPodrozyRepository.findById(klasa1Id).orElseThrow();
            KlasaPodrozy klasa2 = klasaPodrozyRepository.findById(klasa2Id).orElseThrow();

            Bilet b1 = new Bilet();
            b1.setLot(lot1);
            b1.setPasazer(pasazer);
            b1.setKlasaPodrozy(klasa1);
            b1.setNrMiejsca(m1);
            b1.setCena(airlineLogicService.obliczCeneBiletu(lot1.getTrasa().getDystansKm(), klasa1.getNazwa()));
            b1.setDataZakupu(LocalDate.now());
            biletRepository.save(b1);

            Bilet b2 = new Bilet();
            b2.setLot(lot2);
            b2.setPasazer(pasazer);
            b2.setKlasaPodrozy(klasa2);
            b2.setNrMiejsca(m2);
            b2.setCena(airlineLogicService.obliczCeneBiletu(lot2.getTrasa().getDystansKm(), klasa2.getNazwa()));
            b2.setDataZakupu(LocalDate.now());
            biletRepository.save(b2);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Nie udało się zapisać rezerwacji (sprawdź unikalność numeru dokumentu oraz dostępność wybranych miejsc).");
            przygotujModelPrzesiadki(lot1, lot2, auth, model);
            return "rezerwacja-przesiadka";
        }

        if (czyZalogowany) {
            return "redirect:/pax/panel?kupionoPrzesiadka=true";
        }
        return "redirect:/?kupionoPrzesiadka=true&lot1=" + lot1.getNumerLotu()
                + "&lot2=" + lot2.getNumerLotu() + "&miejsce1=" + m1 + "&miejsce2=" + m2;
    }

    private void przygotujModelPrzesiadki(Lot lot1, Lot lot2, Authentication auth, Model model) {
        model.addAttribute("lot1", lot1);
        model.addAttribute("lot2", lot2);
        model.addAttribute("czasPrzesiadkiMin", Duration.between(lot1.getPlanowanyPrzylot(), lot2.getPlanowanyOdlot()).toMinutes());
        model.addAttribute("klasy", klasaPodrozyRepository.findAll());
        model.addAttribute("kabina1", airlineLogicService.zbudujMapeKabiny(lot1.getSamolot().getTypSamolotu()));
        model.addAttribute("kabina2", airlineLogicService.zbudujMapeKabiny(lot2.getSamolot().getTypSamolotu()));
        model.addAttribute("zajeteMiejsca1", biletRepository.findByLotId(lot1.getId()).stream().map(Bilet::getNrMiejsca).collect(Collectors.toList()));
        model.addAttribute("zajeteMiejsca2", biletRepository.findByLotId(lot2.getId()).stream().map(Bilet::getNrMiejsca).collect(Collectors.toList()));
        model.addAttribute("zalogowanyPasazer", pobierzZalogowanegoPasazera(auth));
        dodajStawkiTaryfowe(model);
    }

    private String walidujWyborMiejsca(Lot lot, Integer klasaId, String miejsceUpper, Integer wykluczonyBiletId) {
        return airlineLogicService.walidujWyborMiejsca(
                lot, klasaId, miejsceUpper, biletRepository.findByLotId(lot.getId()), wykluczonyBiletId);
    }

    private String walidujDaneGoscia(String imie, String nazwisko, String email, String numerDokumentu, String dataUrodzenia) {
        if (imie == null || imie.isBlank() || nazwisko == null || nazwisko.isBlank()
                || email == null || email.isBlank() || numerDokumentu == null || numerDokumentu.isBlank()
                || dataUrodzenia == null || dataUrodzenia.isBlank()) {
            return "Uzupełnij wszystkie wymagane dane pasażera.";
        }
        try {
            LocalDate dob = LocalDate.parse(dataUrodzenia.trim());
            if (dob.isAfter(LocalDate.now())) {
                return "Data urodzenia nie może być z przyszłości.";
            }
        } catch (DateTimeParseException e) {
            return "Nieprawidłowy format daty urodzenia.";
        }
        String trimmedEmail = email.trim();
        boolean kontoIstnieje = pasazerRepository.findByEmail(trimmedEmail)
                .filter(p -> p.getHaslo() != null || "jan.kowalski@example.com".equalsIgnoreCase(p.getEmail()))
                .isPresent();
        if (kontoIstnieje) {
            return "Na ten adres e-mail istnieje już zarejestrowane konto — zaloguj się, aby kupić bilet.";
        }
        return null;
    }

    private boolean czyZalogowanyPasazer(Authentication auth) {
        return auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_PAX"));
    }

    private Pasazer pobierzZalogowanegoPasazera(Authentication auth) {
        return czyZalogowanyPasazer(auth) ? pasazerRepository.findByEmail(auth.getName()).orElse(null) : null;
    }

    private Pasazer rozwiazPasazera(boolean czyZalogowany,
                                    Authentication auth,
                                    String imie,
                                    String nazwisko,
                                    String email,
                                    String numerDokumentu,
                                    String dataUrodzenia,
                                    String nrTelefonu) {
        if (czyZalogowany) {
            return pasazerRepository.findByEmail(auth.getName()).orElseThrow();
        }
        String trimmedEmail = email.trim();
        return pasazerRepository.findByEmail(trimmedEmail).orElseGet(() -> {
            Adres adresGoscia = new Adres();
            adresGoscia.setUlica("Rezerwacja online");
            adresGoscia.setNumerDomu("1");
            adresGoscia.setMiasto("Warszawa");
            adresGoscia.setIdPoczty(1);
            adresGoscia.setIdKraju(1);

            Pasazer nowyGosc = new Pasazer();
            nowyGosc.setImie(imie.trim());
            nowyGosc.setNazwisko(nazwisko.trim());
            nowyGosc.setEmail(trimmedEmail);
            nowyGosc.setNumerDokumentu(numerDokumentu.trim());
            nowyGosc.setDataUrodzenia(LocalDate.parse(dataUrodzenia.trim()));
            nowyGosc.setNrTelefonu(nrTelefonu);
            nowyGosc.setAdres(adresGoscia);
            return pasazerRepository.save(nowyGosc);
        });
    }

    @GetMapping("/error/403")
    public String accessDenied() { return "error/403"; }
}
