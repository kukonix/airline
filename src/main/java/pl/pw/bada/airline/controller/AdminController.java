package pl.pw.bada.airline.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.pw.bada.airline.model.*;
import pl.pw.bada.airline.repository.*;
import pl.pw.bada.airline.service.AirlineLogicService;
import pl.pw.bada.airline.service.CrewValidationService;
import pl.pw.bada.airline.service.CrewValidationService.ValidationResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Set<String> DOZWOLONE_STATUSY_LOTU = Set.of("P", "T", "L", "S", "O");

    private final SamolotRepository samolotRepository;
    private final TypSamolotuRepository typSamolotuRepository;
    private final TypPrzegladuRepository typPrzegladuRepository;
    private final PrzegladTechnicznyRepository przegladRepository;
    private final LotRepository lotRepository;
    private final LotniskoRepository lotniskoRepository;
    private final TrasaRepository trasaRepository;
    private final PracownikRepository pracownikRepository;
    private final BiletRepository biletRepository;
    private final PasazerRepository pasazerRepository;
    private final KlasaPodrozyRepository klasaPodrozyRepository;
    private final ZatrudnienieRepository zatrudnienieRepository;
    private final KonfiguracjaMiejscRepository konfiguracjaMiejscRepository;
    private final StanowiskoRepository stanowiskoRepository;
    private final KrajRepository krajRepository;
    private final AirlineLogicService airlineLogicService;
    private final CrewValidationService crewValidationService;
    private final TransactionTemplate transactionTemplate;

    public AdminController(SamolotRepository samolotRepository,
                           TypSamolotuRepository typSamolotuRepository,
                           TypPrzegladuRepository typPrzegladuRepository,
                           PrzegladTechnicznyRepository przegladRepository,
                           LotRepository lotRepository,
                           LotniskoRepository lotniskoRepository,
                           TrasaRepository trasaRepository,
                           PracownikRepository pracownikRepository,
                           BiletRepository biletRepository,
                           PasazerRepository pasazerRepository,
                           KlasaPodrozyRepository klasaPodrozyRepository,
                           ZatrudnienieRepository zatrudnienieRepository,
                           KonfiguracjaMiejscRepository konfiguracjaMiejscRepository,
                           StanowiskoRepository stanowiskoRepository,
                           KrajRepository krajRepository,
                           AirlineLogicService airlineLogicService,
                           CrewValidationService crewValidationService,
                           TransactionTemplate transactionTemplate) {
        this.samolotRepository = samolotRepository;
        this.typSamolotuRepository = typSamolotuRepository;
        this.typPrzegladuRepository = typPrzegladuRepository;
        this.przegladRepository = przegladRepository;
        this.lotRepository = lotRepository;
        this.lotniskoRepository = lotniskoRepository;
        this.trasaRepository = trasaRepository;
        this.pracownikRepository = pracownikRepository;
        this.biletRepository = biletRepository;
        this.pasazerRepository = pasazerRepository;
        this.klasaPodrozyRepository = klasaPodrozyRepository;
        this.zatrudnienieRepository = zatrudnienieRepository;
        this.konfiguracjaMiejscRepository = konfiguracjaMiejscRepository;
        this.stanowiskoRepository = stanowiskoRepository;
        this.krajRepository = krajRepository;
        this.airlineLogicService = airlineLogicService;
        this.crewValidationService = crewValidationService;
        this.transactionTemplate = transactionTemplate;
    }

    // 1. PULPIT GŁÓWNY Z KAFELKAMI
    @GetMapping("/panel")
    public String dashboard(Model model) {
        model.addAttribute("liczbaSamolotow", samolotRepository.count());
        model.addAttribute("liczbaLotow", lotRepository.count());
        model.addAttribute("liczbaPasazerow", pasazerRepository.count());
        model.addAttribute("liczbaBiletow", biletRepository.count());
        model.addAttribute("liczbaPracownikow", pracownikRepository.count());
        return "admin/panel";
    }

    // 2. MODUŁ FLOTY SAMOLOTÓW
    @GetMapping("/flota")
    public String flota(Model model) {
        model.addAttribute("samoloty", samolotRepository.findAll());
        model.addAttribute("typySamolotow", typSamolotuRepository.findAll());
        model.addAttribute("typyPrzegladow", typPrzegladuRepository.findAll());
        model.addAttribute("przeglady", przegladRepository.findAll());
        return "admin/flota";
    }

    @PostMapping("/flota/dodaj")
    public String dodajSamolot(@RequestParam String numerRejestracyjny,
                               @RequestParam String numerSeryjny,
                               @RequestParam String dataProdukcji,
                               @RequestParam String dataZakupu,
                               @RequestParam Double wylataneGodziny,
                               @RequestParam Integer typId,
                               RedirectAttributes ra) {
        try {
            Samolot s = new Samolot();
            s.setNumerRejestracyjny(numerRejestracyjny.toUpperCase().trim());
            s.setNumerSeryjny(numerSeryjny.toUpperCase().trim());
            s.setDataProdukcji(LocalDate.parse(dataProdukcji));
            s.setDataZakupu(LocalDate.parse(dataZakupu));
            s.setWylataneGodziny(wylataneGodziny);
            s.setStatusTechniczny("A");
            s.setTypSamolotu(typSamolotuRepository.findById(typId).orElseThrow());
            samolotRepository.save(s);
            ra.addFlashAttribute("success", "Dodano nowy samolot " + s.getNumerRejestracyjny() + " do floty.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Błąd dodawania samolotu (sprawdź unikalność rejestracji/numeru seryjnego i daty).");
        }
        return "redirect:/admin/flota";
    }

    @PostMapping("/flota/przeglad")
    public String wyslijNaPrzeglad(@RequestParam Integer samolotId,
                                   @RequestParam Integer typPrzegladuId,
                                   @RequestParam BigDecimal koszt,
                                   @RequestParam(required = false) String opisUsterek,
                                   RedirectAttributes ra) {
        Samolot s = samolotRepository.findById(samolotId).orElseThrow();
        TypPrzegladu tp = typPrzegladuRepository.findById(typPrzegladuId).orElseThrow();

        s.setStatusTechniczny("S");
        samolotRepository.save(s);

        PrzegladTechniczny p = new PrzegladTechniczny();
        p.setSamolot(s);
        p.setTypPrzegladu(tp);
        p.setDataRozpoczecia(LocalDate.now());
        p.setKoszt(koszt);
        p.setWynikInspekcji("W trakcie");
        p.setOpisUsterek(opisUsterek);
        przegladRepository.save(p);

        ra.addFlashAttribute("success", "Samolot " + s.getNumerRejestracyjny() + " został skierowany na " + tp.getNazwa() + ".");
        return "redirect:/admin/flota";
    }

    private boolean czyPrzegladAktywny(PrzegladTechniczny p) {
        return p.getDataZakonczenia() == null || "W trakcie".equalsIgnoreCase(p.getWynikInspekcji());
    }

    private LocalDate bezpiecznaDataZakonczenia(PrzegladTechniczny p) {
        LocalDate dzis = LocalDate.now();
        return (p.getDataRozpoczecia() != null && dzis.isBefore(p.getDataRozpoczecia()))
                ? p.getDataRozpoczecia()
                : dzis;
    }

    @PostMapping("/flota/status/{id}")
    public String zmienStatusSamolotu(@PathVariable Integer id, @RequestParam String status, RedirectAttributes ra) {
        Samolot s = samolotRepository.findById(id).orElseThrow();
        s.setStatusTechniczny(status);
        samolotRepository.save(s);

        int zamknietePrzeglady = 0;
        if (!"S".equalsIgnoreCase(status)) {
            List<PrzegladTechniczny> aktywne = przegladRepository.findBySamolotId(id).stream()
                    .filter(this::czyPrzegladAktywny)
                    .toList();
            if (!aktywne.isEmpty()) {
                String wynik = "A".equalsIgnoreCase(status) ? "Pozytywny" : "Przerwany";
                for (PrzegladTechniczny p : aktywne) {
                    p.setDataZakonczenia(bezpiecznaDataZakonczenia(p));
                    p.setWynikInspekcji(wynik);
                }
                przegladRepository.saveAll(aktywne);
                zamknietePrzeglady = aktywne.size();
            }
        }

        String msg = "Zmieniono status techniczny samolotu " + s.getNumerRejestracyjny() + " na: " + status;
        if (zamknietePrzeglady > 0) {
            msg += " (zakończono otwarte przeglądy: " + zamknietePrzeglady + ")";
        }
        ra.addFlashAttribute("success", msg + ".");
        return "redirect:/admin/flota";
    }

    @PostMapping("/flota/przeglad/{id}/zakoncz")
    public String zakonczPrzeglad(@PathVariable Integer id,
                                  @RequestParam(defaultValue = "Pozytywny") String wynik,
                                  RedirectAttributes ra) {
        PrzegladTechniczny p = przegladRepository.findById(id).orElseThrow();
        String wynikNormalizowany = "Negatywny".equalsIgnoreCase(wynik) ? "Negatywny" : "Pozytywny";

        p.setDataZakonczenia(bezpiecznaDataZakonczenia(p));
        p.setWynikInspekcji(wynikNormalizowany);
        przegladRepository.save(p);

        Samolot samolot = p.getSamolot();
        boolean inneAktywne = przegladRepository.findBySamolotId(samolot.getId()).stream()
                .anyMatch(this::czyPrzegladAktywny);
        if ("Pozytywny".equals(wynikNormalizowany) && !inneAktywne) {
            samolot.setStatusTechniczny("A");
            samolotRepository.save(samolot);
            ra.addFlashAttribute("success", "Zakończono przegląd #" + id + " (" + wynikNormalizowany + "). Samolot "
                    + samolot.getNumerRejestracyjny() + " wrócił do służby (status A).");
        } else {
            ra.addFlashAttribute("success", "Zakończono przegląd #" + id + " z wynikiem: " + wynikNormalizowany + ".");
        }
        return "redirect:/admin/flota";
    }

    @PostMapping("/flota/usun/{id}")
    public String usunSamolot(@PathVariable Integer id, RedirectAttributes ra) {
        try {
            samolotRepository.deleteById(id);
            ra.addFlashAttribute("success", "Samolot został usunięty z floty.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Nie można usunąć samolotu, ponieważ jest przypisany do istniejących lotów lub przeglądów.");
        }
        return "redirect:/admin/flota";
    }

    // 3. MODUŁ LOTÓW, TRAS, LOTNISK I ZAŁÓG
    @GetMapping("/loty")
    public String loty(@RequestParam(required = false) String dataFilter,
                       @RequestParam(required = false) String nrLotuFilter,
                       @RequestParam(required = false) String samolotFilter,
                       @RequestParam(required = false) Integer lotniskoFilter,
                       Model model) {
        LocalDate filterDate = (dataFilter != null && !dataFilter.isBlank()) ? LocalDate.parse(dataFilter) : null;

        List<Lot> przefiltrowaneLoty = lotRepository.findAllWithZaloga().stream()
                .filter(l -> filterDate == null || l.getPlanowanyOdlot().toLocalDate().equals(filterDate))
                .filter(l -> nrLotuFilter == null || nrLotuFilter.isBlank()
                        || l.getNumerLotu().toLowerCase().contains(nrLotuFilter.trim().toLowerCase()))
                .filter(l -> samolotFilter == null || samolotFilter.isBlank()
                        || l.getSamolot().getNumerRejestracyjny().toLowerCase().contains(samolotFilter.trim().toLowerCase()))
                .filter(l -> lotniskoFilter == null
                        || l.getTrasa().getLotniskoOdlotu().getId().equals(lotniskoFilter)
                        || l.getTrasa().getLotniskoPrzylotu().getId().equals(lotniskoFilter))
                .sorted(java.util.Comparator.comparing(Lot::getPlanowanyOdlot))
                .toList();

        List<Pracownik> wszyscyPracownicy = pracownikRepository.findAll();
        List<Pracownik> piloci = wszyscyPracownicy.stream()
                .filter(p -> {
                    String r = p.getAktualneStanowisko().toLowerCase();
                    return r.contains("kapitan") || r.contains("oficer");
                })
                .toList();
        List<Pracownik> personelPokladowy = wszyscyPracownicy.stream()
                .filter(p -> p.getAktualneStanowisko().toLowerCase().contains("steward"))
                .toList();
        List<Pracownik> pozostaliPracownicy = wszyscyPracownicy.stream()
                .filter(p -> !piloci.contains(p) && !personelPokladowy.contains(p))
                .toList();

        model.addAttribute("loty", przefiltrowaneLoty);
        model.addAttribute("trasy", trasaRepository.findAll());
        model.addAttribute("lotniska", lotniskoRepository.findAll());
        model.addAttribute("kraje", krajRepository.findAll());
        model.addAttribute("samoloty", samolotRepository.findAll());
        model.addAttribute("pracownicy", wszyscyPracownicy);
        model.addAttribute("piloci", piloci);
        model.addAttribute("personelPokladowy", personelPokladowy);
        model.addAttribute("pozostaliPracownicy", pozostaliPracownicy);

        model.addAttribute("dataFilter", dataFilter);
        model.addAttribute("nrLotuFilter", nrLotuFilter);
        model.addAttribute("samolotFilter", samolotFilter);
        model.addAttribute("lotniskoFilter", lotniskoFilter);
        return "admin/loty";
    }

    private int parsujOffsetUtc(String strefa) {
        if (strefa == null || strefa.isBlank()) return 0;
        String clean = strefa.toUpperCase().replace("UTC", "").replace("GMT", "").trim();
        if (clean.isEmpty()) return 0;
        try {
            return Integer.parseInt(clean.replace("+", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private LocalDateTime obliczPrzylotZeStrefa(LocalDateTime odlot, Trasa trasa, TypSamolotu typSamolotu) {
        int predkosc = (typSamolotu.getPredkoscPrzelotowa() != null && typSamolotu.getPredkoscPrzelotowa() > 0)
                ? typSamolotu.getPredkoscPrzelotowa() : 820;
        // Czas przelotu w minutach + 25 min na kołowanie, start i podejście do lądowania
        long minutyLotu = Math.round((trasa.getDystansKm() / (double) predkosc) * 60.0) + 25;

        int utcOdlot = parsujOffsetUtc(trasa.getLotniskoOdlotu().getStrefaCzasowa());
        int utcPrzylot = parsujOffsetUtc(trasa.getLotniskoPrzylotu().getStrefaCzasowa());
        int roznicaStrefGodziny = utcPrzylot - utcOdlot;

        return odlot.plusMinutes(minutyLotu).plusHours(roznicaStrefGodziny);
    }
    @PostMapping("/loty/lotnisko/dodaj")
    public String dodajLotnisko(@RequestParam String kodIata,
                                @RequestParam String kodIcao,
                                @RequestParam String nazwa,
                                @RequestParam String miasto,
                                @RequestParam String strefaCzasowa,
                                @RequestParam(defaultValue = "N") String czyBaza,
                                @RequestParam(defaultValue = "1") Integer krajId,
                                RedirectAttributes ra) {
        try {
            Lotnisko l = new Lotnisko();
            l.setKodIata(kodIata.toUpperCase().trim());
            l.setKodIcao(kodIcao.toUpperCase().trim());
            l.setNazwa(nazwa.trim());
            l.setMiasto(miasto.trim());
            l.setStrefaCzasowa(strefaCzasowa.trim());
            l.setCzyBaza(czyBaza);
            l.setIdKraju(airlineLogicService.rozwiazKrajId(krajId, 1));
            lotniskoRepository.save(l);
            ra.addFlashAttribute("success", "Dodano nowe lotnisko: " + l.getMiasto() + " (" + l.getKodIata() + ").");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Błąd dodawania lotniska (sprawdź unikalność kodów IATA i ICAO).");
        }
        return "redirect:/admin/loty";
    }

    private Optional<Integer> wyznaczDystansTrasy(Lotnisko odlot, Lotnisko przylot) {
        Optional<Trasa> powrotna = trasaRepository.findByLotniskoOdlotuIdAndLotniskoPrzylotuId(przylot.getId(), odlot.getId());
        if (powrotna.isPresent() && powrotna.get().getDystansKm() != null) {
            return Optional.of(powrotna.get().getDystansKm());
        }
        return airlineLogicService.obliczDystansKm(odlot.getKodIata(), przylot.getKodIata());
    }

    @GetMapping("/loty/trasa/szacuj")
    @ResponseBody
    public Map<String, Object> szacujTrase(@RequestParam Integer odlotId, @RequestParam Integer przylotId) {
        if (odlotId == null || przylotId == null || odlotId.equals(przylotId)) {
            return Map.of("auto", false);
        }
        Optional<Lotnisko> odlotOpt = lotniskoRepository.findById(odlotId);
        Optional<Lotnisko> przylotOpt = lotniskoRepository.findById(przylotId);
        if (odlotOpt.isEmpty() || przylotOpt.isEmpty()) {
            return Map.of("auto", false);
        }

        Optional<Integer> dystansOpt = wyznaczDystansTrasy(odlotOpt.get(), przylotOpt.get());
        return dystansOpt.<Map<String, Object>>map(d -> Map.of("dystansKm", d, "auto", true))
                .orElseGet(() -> Map.of("auto", false));
    }

    @PostMapping("/loty/trasa/dodaj")
    public String dodajTrase(@RequestParam Integer odlotId,
                             @RequestParam Integer przylotId,
                             @RequestParam(required = false) Integer dystansKm,
                             RedirectAttributes ra) {
        if (odlotId.equals(przylotId)) {
            ra.addFlashAttribute("error", "Lotnisko odlotu i przylotu nie mogą być takie same.");
            return "redirect:/admin/loty";
        }
        try {
            Lotnisko odlot = lotniskoRepository.findById(odlotId).orElseThrow();
            Lotnisko przylot = lotniskoRepository.findById(przylotId).orElseThrow();

            Integer wyliczonyDystans = dystansKm != null
                    ? dystansKm
                    : wyznaczDystansTrasy(odlot, przylot).orElse(null);
            if (wyliczonyDystans == null) {
                ra.addFlashAttribute("error", "Nie znamy współrzędnych wybranego lotniska — wpisz dystans (km) ręcznie.");
                return "redirect:/admin/loty";
            }
            if (wyliczonyDystans <= 0) {
                ra.addFlashAttribute("error", "Dystans musi być większy od zera.");
                return "redirect:/admin/loty";
            }

            int wyliczonyCzas = airlineLogicService.obliczStandardowyCzasLotuMin(wyliczonyDystans);

            Trasa t = new Trasa();
            t.setLotniskoOdlotu(odlot);
            t.setLotniskoPrzylotu(przylot);
            t.setKodTrasy(odlot.getKodIata() + "-" + przylot.getKodIata());
            t.setDystansKm(wyliczonyDystans);
            t.setStandardowyCzasLotu(wyliczonyCzas);
            t.setCzyAktywna("T");
            trasaRepository.save(t);
            ra.addFlashAttribute("success", "Utworzono nową trasę: " + t.getKodTrasy()
                    + " (" + wyliczonyDystans + " km, " + wyliczonyCzas + " min).");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Nie udało się utworzyć trasy (taki kod trasy może już istnieć).");
        }
        return "redirect:/admin/loty";
    }

    private String generujNumerLotuPowrotnego(String numerBazowy, String recznyPowrot) {
        String wynik;
        if (recznyPowrot != null && !recznyPowrot.isBlank()) {
            wynik = recznyPowrot.toUpperCase().trim();
        } else {
            String baza = numerBazowy.toUpperCase().trim();
            int idx = baza.length();
            while (idx > 0 && Character.isDigit(baza.charAt(idx - 1))) {
                idx--;
            }
            if (idx < baza.length()) {
                String prefix = baza.substring(0, idx);
                String numStr = baza.substring(idx);
                int nextNum = Integer.parseInt(numStr) + 1;
                wynik = prefix + String.format("%0" + numStr.length() + "d", nextNum);
            } else {
                wynik = baza + "R";
            }
        }
        return wynik.length() > 10 ? wynik.substring(0, 10) : wynik;
    }

    @PostMapping("/loty/dodaj")
    public String dodajLot(@RequestParam String numerLotu,
                           @RequestParam Integer trasaId,
                           @RequestParam Integer samolotId,
                           @RequestParam String planowanyOdlot,
                           @RequestParam(required = false) String planowanyPrzylot,
                           @RequestParam(required = false) String bramka,
                           @RequestParam(required = false) List<Integer> zalogaIds,
                           @RequestParam(defaultValue = "false") boolean autoZaloga,
                           @RequestParam(defaultValue = "false") boolean cykliczny,
                           @RequestParam(required = false) List<Integer> dniTygodnia,
                           @RequestParam(defaultValue = "4") int liczbaTygodni,
                           @RequestParam(defaultValue = "false") boolean generujPowrot,
                           @RequestParam(defaultValue = "60") Integer czasPrzerwyMin,
                           @RequestParam(required = false) String numerLotuPowrotnego,
                           RedirectAttributes ra) {
        try {
            Trasa trasa = trasaRepository.findById(trasaId).orElseThrow();
            Samolot samolot = samolotRepository.findById(samolotId).orElseThrow();
            TypSamolotu typ = samolot.getTypSamolotu();

            if ("S".equalsIgnoreCase(samolot.getStatusTechniczny()) || "W".equalsIgnoreCase(samolot.getStatusTechniczny())) {
                ra.addFlashAttribute("error", "BLOKADA OPERACYJNA: Samolot " + samolot.getNumerRejestracyjny()
                        + " jest obecnie w serwisie lub wycofany (status " + samolot.getStatusTechniczny() + ").");
                return "redirect:/admin/loty";
            }

            // 1. WALIDACJA ZASIĘGU SAMOLOTU (np. blokada B737 na trasie WAW-LAX)
            if (typ.getZasiegKm() != null && trasa.getDystansKm() > typ.getZasiegKm()) {
                ra.addFlashAttribute("error", "BLOKADA OPERACYJNA: Samolot " + typ.getProducent() + " " + typ.getModel()
                        + " (" + samolot.getNumerRejestracyjny() + ") ma maksymalny zasięg " + typ.getZasiegKm()
                        + " km, a wybrana trasa " + trasa.getKodTrasy() + " liczy " + trasa.getDystansKm() + " km!");
                return "redirect:/admin/loty";
            }

            LocalDateTime startOdlot = LocalDateTime.parse(planowanyOdlot);
            LocalDateTime wyliczonyPrzylot = (planowanyPrzylot != null && !planowanyPrzylot.isBlank())
                    ? LocalDateTime.parse(planowanyPrzylot)
                    : obliczPrzylotZeStrefa(startOdlot, trasa, typ);

            if (!wyliczonyPrzylot.isAfter(startOdlot)) {
                ra.addFlashAttribute("error", "Planowany przylot musi być późniejszy niż planowany odlot.");
                return "redirect:/admin/loty";
            }

            if (generujPowrot && (czasPrzerwyMin == null || czasPrzerwyMin < 30)) {
                ra.addFlashAttribute("error", "Czas przerwy przed lotem powrotnym musi wynosić co najmniej 30 minut (bufor operacyjny).");
                return "redirect:/admin/loty";
            }

            if (cykliczny && (dniTygodnia == null || dniTygodnia.isEmpty())) {
                ra.addFlashAttribute("error", "Dla lotu cyklicznego wybierz co najmniej jeden dzień tygodnia.");
                return "redirect:/admin/loty";
            }

            if (cykliczny && (liczbaTygodni < 1 || liczbaTygodni > 52)) {
                ra.addFlashAttribute("error", "Okres powtarzania lotu cyklicznego musi wynosić od 1 do 52 tygodni.");
                return "redirect:/admin/loty";
            }

            long czasTrwaniaWKalendarzuMin = java.time.Duration.between(startOdlot, wyliczonyPrzylot).toMinutes();
            List<Pracownik> recznaZaloga = (zalogaIds != null && !zalogaIds.isEmpty())
                    ? pracownikRepository.findAllById(zalogaIds) : List.of();
            List<Pracownik> wszyscyPracownicy = pracownikRepository.findAll();

            // 2. TWORZENIE POJEDYNCZEGO LOTU LUB SERII CYKLICZNEJ NA NAJBLIŻSZE TYGODNIE
            List<LocalDateTime> terminyOdlotow = new ArrayList<>();
            if (cykliczny) {
                LocalDate dzienStart = startOdlot.toLocalDate();
                LocalDate dzienKoniec = dzienStart.plusWeeks(liczbaTygodni);
                for (LocalDate d = dzienStart; d.isBefore(dzienKoniec); d = d.plusDays(1)) {
                    if (dniTygodnia.contains(d.getDayOfWeek().getValue())) {
                        terminyOdlotow.add(LocalDateTime.of(d, startOdlot.toLocalTime()));
                    }
                }
            } else {
                terminyOdlotow.add(startOdlot);
            }

            Trasa trasaPowrotna = null;
            String nrPowrot = null;
            if (generujPowrot) {
                trasaPowrotna = trasaRepository
                        .findByLotniskoOdlotuIdAndLotniskoPrzylotuId(
                                trasa.getLotniskoPrzylotu().getId(),
                                trasa.getLotniskoOdlotu().getId())
                        .orElseGet(() -> {
                            Trasa t = new Trasa();
                            t.setLotniskoOdlotu(trasa.getLotniskoPrzylotu());
                            t.setLotniskoPrzylotu(trasa.getLotniskoOdlotu());
                            t.setKodTrasy(trasa.getLotniskoPrzylotu().getKodIata() + "-" + trasa.getLotniskoOdlotu().getKodIata());
                            t.setDystansKm(trasa.getDystansKm());
                            t.setStandardowyCzasLotu(trasa.getStandardowyCzasLotu());
                            t.setCzyAktywna("T");
                            return t;
                        });
                nrPowrot = generujNumerLotuPowrotnego(numerLotu, numerLotuPowrotnego);
            }

            List<Lot> istniejaceLoty = new ArrayList<>(lotRepository.findAllWithZaloga());
            List<Lot> doZapisu = new ArrayList<>();
            boolean ostrzezenieObsada = false;

            for (LocalDateTime dtOdlot : terminyOdlotow) {
                LocalDateTime dtPrzylot = dtOdlot.plusMinutes(czasTrwaniaWKalendarzuMin);

                Optional<Lot> konfliktSamolot = airlineLogicService.znajdzKonfliktSamolotu(
                        samolot.getId(), dtOdlot, dtPrzylot, trasa, null, istniejaceLoty);
                if (konfliktSamolot.isPresent()) {
                    Lot k = konfliktSamolot.get();
                    ra.addFlashAttribute("error", "KONFLIKT SAMOLOTU: Maszyna " + samolot.getNumerRejestracyjny()
                            + " obsługuje w tym czasie lot " + k.getNumerLotu()
                            + " (" + k.getPlanowanyOdlot().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + ").");
                    return "redirect:/admin/loty";
                }

                List<Pracownik> zalogaLotu;
                if (autoZaloga) {
                    zalogaLotu = airlineLogicService.dobierzDostepnaZaloge(
                            typ, dtOdlot, dtPrzylot, trasa, null, wszyscyPracownicy, istniejaceLoty);
                } else {
                    List<String> konfliktyZalogi = airlineLogicService.sprawdzKonfliktyZalogi(
                            recznaZaloga, dtOdlot, dtPrzylot, trasa, null, istniejaceLoty);
                    if (!konfliktyZalogi.isEmpty()) {
                        ra.addFlashAttribute("error", "KONFLIKT ZAŁOGI: " + String.join("; ", konfliktyZalogi));
                        return "redirect:/admin/loty";
                    }
                    zalogaLotu = new ArrayList<>(recznaZaloga);
                }

                if (!czyObsadaKompletna(zalogaLotu, typ)) {
                    ostrzezenieObsada = true;
                }

                Lot lot = new Lot();
                String nrGlowny = numerLotu.toUpperCase().trim();
                lot.setNumerLotu(nrGlowny.length() > 10 ? nrGlowny.substring(0, 10) : nrGlowny);
                lot.setTrasa(trasa);
                lot.setSamolot(samolot);
                lot.setPlanowanyOdlot(dtOdlot);
                lot.setPlanowanyPrzylot(dtPrzylot);
                lot.setStatusLotu("P");
                lot.setBramka(bramka != null && !bramka.isBlank() ? bramka.toUpperCase().trim() : null);
                lot.setZaloga(zalogaLotu);
                doZapisu.add(lot);
                istniejaceLoty.add(lot);

                if (generujPowrot) {
                    LocalDateTime powrotOdlot = dtPrzylot.plusMinutes(czasPrzerwyMin);
                    LocalDateTime powrotPrzylot = obliczPrzylotZeStrefa(powrotOdlot, trasaPowrotna, typ);
                    if (!powrotPrzylot.isAfter(powrotOdlot)) {
                        ra.addFlashAttribute("error", "Wyliczony przylot lotu powrotnego musi być późniejszy niż odlot.");
                        return "redirect:/admin/loty";
                    }

                    Optional<Lot> konfliktPowrot = airlineLogicService.znajdzKonfliktSamolotu(
                            samolot.getId(), powrotOdlot, powrotPrzylot, trasaPowrotna, null, istniejaceLoty);
                    if (konfliktPowrot.isPresent()) {
                        Lot k = konfliktPowrot.get();
                        ra.addFlashAttribute("error", "KONFLIKT SAMOLOTU (lot powrotny): Maszyna " + samolot.getNumerRejestracyjny()
                                + " obsługuje w tym czasie lot " + k.getNumerLotu()
                                + " (" + k.getPlanowanyOdlot().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + ").");
                        return "redirect:/admin/loty";
                    }

                    List<Pracownik> zalogaPowrot;
                    if (autoZaloga) {
                        zalogaPowrot = airlineLogicService.dobierzDostepnaZaloge(
                                typ, powrotOdlot, powrotPrzylot, trasaPowrotna, null, wszyscyPracownicy, istniejaceLoty);
                    } else {
                        List<String> konfliktyZalogiPowrot = airlineLogicService.sprawdzKonfliktyZalogi(
                                recznaZaloga, powrotOdlot, powrotPrzylot, trasaPowrotna, null, istniejaceLoty);
                        if (!konfliktyZalogiPowrot.isEmpty()) {
                            ra.addFlashAttribute("error", "KONFLIKT ZAŁOGI (lot powrotny): " + String.join("; ", konfliktyZalogiPowrot));
                            return "redirect:/admin/loty";
                        }
                        zalogaPowrot = new ArrayList<>(recznaZaloga);
                    }

                    if (!czyObsadaKompletna(zalogaPowrot, typ)) {
                        ostrzezenieObsada = true;
                    }

                    Lot lotPowrotny = new Lot();
                    lotPowrotny.setNumerLotu(nrPowrot);
                    lotPowrotny.setTrasa(trasaPowrotna);
                    lotPowrotny.setSamolot(samolot);
                    lotPowrotny.setPlanowanyOdlot(powrotOdlot);
                    lotPowrotny.setPlanowanyPrzylot(powrotPrzylot);
                    lotPowrotny.setStatusLotu("P");
                    lotPowrotny.setBramka(null);
                    lotPowrotny.setZaloga(zalogaPowrot);
                    doZapisu.add(lotPowrotny);
                    istniejaceLoty.add(lotPowrotny);
                }
            }

            if (trasaPowrotna != null && trasaPowrotna.getId() == null) {
                trasaRepository.save(trasaPowrotna);
            }
            lotRepository.saveAll(doZapisu);

            StringBuilder msg = new StringBuilder("Utworzono " + doZapisu.size() + " lot(ów) " + numerLotu.toUpperCase());
            if (generujPowrot) {
                msg.append(" wraz z powrotem ").append(nrPowrot).append(" (").append(trasaPowrotna.getKodTrasy()).append(")");
            } else {
                msg.append(" na trasie ").append(trasa.getKodTrasy());
            }
            msg.append(" (samolot: ").append(samolot.getNumerRejestracyjny()).append(").");
            ra.addFlashAttribute("success", msg.toString());
            if (ostrzezenieObsada) {
                ra.addFlashAttribute("warning", "Uwaga: co najmniej jeden lot ma niepełny skład załogi (wymagane min. "
                        + typ.getWymaganaZaloga() + " os. oraz Kapitan).");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Błąd tworzenia lotu: " + e.getMessage());
        }
        return "redirect:/admin/loty";
    }

    @PostMapping("/loty/edytuj/{id}")
    public String edytujLot(@PathVariable Integer id,
                            @RequestParam Integer samolotId,
                            @RequestParam String statusLotu,
                            @RequestParam(required = false) String bramka,
                            @RequestParam(required = false) List<Integer> zalogaIds,
                            RedirectAttributes ra) {
        Lot lot = lotRepository.findById(id).orElseThrow();
        Samolot samolot = samolotRepository.findById(samolotId).orElseThrow();
        TypSamolotu typ = samolot.getTypSamolotu();

        String statusUpper = statusLotu == null ? "" : statusLotu.trim().toUpperCase();
        if (!DOZWOLONE_STATUSY_LOTU.contains(statusUpper)) {
            ra.addFlashAttribute("error", "Nieprawidłowy status lotu: " + statusLotu + ".");
            return "redirect:/admin/loty";
        }

        boolean aktywnyLot = !"L".equals(statusUpper) && !"O".equals(statusUpper);
        if (aktywnyLot
                && ("S".equalsIgnoreCase(samolot.getStatusTechniczny()) || "W".equalsIgnoreCase(samolot.getStatusTechniczny()))) {
            ra.addFlashAttribute("error", "BLOKADA OPERACYJNA: Samolot " + samolot.getNumerRejestracyjny()
                    + " jest obecnie w serwisie lub wycofany (status " + samolot.getStatusTechniczny() + ").");
            return "redirect:/admin/loty";
        }

        if (typ.getZasiegKm() != null && lot.getTrasa().getDystansKm() > typ.getZasiegKm()) {
            ra.addFlashAttribute("error", "BLOKADA OPERACYJNA: Samolot " + typ.getProducent() + " " + typ.getModel()
                    + " (" + samolot.getNumerRejestracyjny() + ") ma maksymalny zasięg " + typ.getZasiegKm()
                    + " km, a trasa " + lot.getTrasa().getKodTrasy() + " liczy " + lot.getTrasa().getDystansKm() + " km!");
            return "redirect:/admin/loty";
        }

        if (aktywnyLot) {
            Optional<Lot> konfliktSamolot = airlineLogicService.znajdzKonfliktSamolotu(
                    samolot.getId(), lot.getPlanowanyOdlot(), lot.getPlanowanyPrzylot(),
                    lot.getTrasa(), id, lotRepository.findAllWithZaloga());
            if (konfliktSamolot.isPresent()) {
                ra.addFlashAttribute("error", "KONFLIKT SAMOLOTU: " + samolot.getNumerRejestracyjny()
                        + " jest już przypisany do lotu " + konfliktSamolot.get().getNumerLotu() + " w tym samym czasie.");
                return "redirect:/admin/loty";
            }
        }

        String poprzedniStatus = lot.getStatusLotu();
        List<Pracownik> nowaZaloga = zalogaIds != null ? pracownikRepository.findAllById(zalogaIds) : null;
        List<Pracownik> efektywnaZaloga = nowaZaloga != null ? nowaZaloga : lot.getZaloga();

        if ("T".equals(statusUpper)) {
            String bladR5 = airlineLogicService.walidujZalogeDoStartu(efektywnaZaloga);
            if (bladR5 != null) {
                ra.addFlashAttribute("error", bladR5);
                return "redirect:/admin/loty";
            }
        }

        if (aktywnyLot && nowaZaloga != null) {
            List<String> konflikty = airlineLogicService.sprawdzKonfliktyZalogi(
                    nowaZaloga, lot.getPlanowanyOdlot(), lot.getPlanowanyPrzylot(),
                    lot.getTrasa(), id, lotRepository.findAllWithZaloga());
            if (!konflikty.isEmpty()) {
                ra.addFlashAttribute("error", "KONFLIKT ZAŁOGI: " + String.join("; ", konflikty));
                return "redirect:/admin/loty";
            }
        }

        lot.setSamolot(samolot);
        lot.setBramka(bramka != null && !bramka.isBlank() ? bramka.toUpperCase().trim() : null);
        if (nowaZaloga != null) {
            lot.setZaloga(nowaZaloga);
        }
        double dodanyNalot = airlineLogicService.zastosujZmianeStatusuLotu(lot, poprzedniStatus, statusUpper);
        if (dodanyNalot > 0) {
            samolotRepository.save(lot.getSamolot());
        }
        lotRepository.save(lot);

        String msg = "Zaktualizowano parametry lotu " + lot.getNumerLotu() + ".";
        if (dodanyNalot > 0) {
            msg += " Dodano +" + dodanyNalot + " h nalotu dla samolotu " + lot.getSamolot().getNumerRejestracyjny() + ".";
        }
        ra.addFlashAttribute("success", msg);
        return "redirect:/admin/loty";
    }

    @PostMapping("/loty/{id}/zaloga")
    public String aktualizujZalogeLotu(@PathVariable Integer id,
                                       @RequestParam(required = false) List<Integer> zalogaIds,
                                       RedirectAttributes ra) {
        Lot lot = lotRepository.findById(id).orElseThrow();
        List<Pracownik> nowaZaloga = (zalogaIds != null && !zalogaIds.isEmpty())
                ? pracownikRepository.findAllById(zalogaIds) : new ArrayList<>();

        List<String> konflikty = airlineLogicService.sprawdzKonfliktyZalogi(
                nowaZaloga, lot.getPlanowanyOdlot(), lot.getPlanowanyPrzylot(),
                lot.getTrasa(), id, lotRepository.findAllWithZaloga());
        if (!konflikty.isEmpty()) {
            ra.addFlashAttribute("error", "KONFLIKT ZAŁOGI: " + String.join("; ", konflikty));
            return "redirect:/admin/loty";
        }

        lot.setZaloga(nowaZaloga);
        lotRepository.save(lot);

        ra.addFlashAttribute("success", "Zaktualizowano obsadę załogi dla lotu " + lot.getNumerLotu()
                + " (" + nowaZaloga.size() + " os.).");
        if (!czyObsadaKompletna(nowaZaloga, lot.getSamolot().getTypSamolotu())) {
            ra.addFlashAttribute("warning", "Uwaga: obsada lotu " + lot.getNumerLotu()
                    + " jest niepełna (wymagane min. " + lot.getSamolot().getTypSamolotu().getWymaganaZaloga()
                    + " os. oraz Kapitan).");
        }
        return "redirect:/admin/loty";
    }

    @PostMapping("/loty/{id}/auto-zaloga")
    public String autoDobierzZaloge(@PathVariable Integer id, RedirectAttributes ra) {
        Lot lot = lotRepository.findById(id).orElseThrow();
        TypSamolotu typ = lot.getSamolot().getTypSamolotu();
        List<Pracownik> dobrana = airlineLogicService.dobierzDostepnaZaloge(
                typ, lot.getPlanowanyOdlot(), lot.getPlanowanyPrzylot(),
                lot.getTrasa(), id, pracownikRepository.findAll(), lotRepository.findAllWithZaloga());

        lot.setZaloga(dobrana);
        lotRepository.save(lot);

        ra.addFlashAttribute("success", "Automatycznie dobrano " + dobrana.size()
                + " dostępnych członków załogi dla lotu " + lot.getNumerLotu() + ".");
        if (!czyObsadaKompletna(dobrana, typ)) {
            ra.addFlashAttribute("warning", "Brak wystarczającej liczby dostępnych pracowników (wymagane min. "
                    + typ.getWymaganaZaloga() + " os. oraz Kapitan).");
        }
        return "redirect:/admin/loty";
    }

    private boolean czyObsadaKompletna(List<Pracownik> zaloga, TypSamolotu typ) {
        int wymagana = typ.getWymaganaZaloga() != null ? typ.getWymaganaZaloga() : 1;
        boolean maKapitana = zaloga.stream().anyMatch(p -> p.getAktualneStanowisko().toLowerCase().contains("kapitan"));
        return maKapitana && zaloga.size() >= wymagana;
    }

    @PostMapping("/loty/usun/{id}")
    public String usunLot(@PathVariable Integer id, RedirectAttributes ra) {
        try {
            lotRepository.deleteById(id);
            ra.addFlashAttribute("success", "Lot został usunięty z rozkładu.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Nie można usunąć lotu, ponieważ pasażerowie mają już na niego wykupione bilety.");
        }
        return "redirect:/admin/loty";
    }

    @GetMapping("/loty/{id}/manifest")
    public String manifestLotu(@PathVariable Integer id, Model model) {
        Lot lot = lotRepository.findByIdWithZaloga(id).orElseThrow();
        List<Bilet> bilety = biletRepository.findByLotId(id).stream()
                .sorted(Comparator.comparing(Bilet::getNrMiejsca))
                .toList();
        BigDecimal sumaPrzychodow = bilety.stream()
                .map(Bilet::getCena)
                .filter(c -> c != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int pojemnosc = konfiguracjaMiejscRepository.findByIdTypu(lot.getSamolot().getTypSamolotu().getId()).stream()
                .mapToInt(KonfiguracjaMiejsc::getLiczbaMiejsc)
                .sum();

        model.addAttribute("lot", lot);
        model.addAttribute("bilety", bilety);
        model.addAttribute("sumaPrzychodow", sumaPrzychodow);
        model.addAttribute("pojemnosc", pojemnosc);
        return "admin/manifest";
    }

    // 4. MODUŁ KLIENTÓW I ZARZĄDZANIA REZERWACJAMI (WIDOCZNE U KLIENTA)
    @GetMapping("/klienci")
    public String klienci(Model model) {
        model.addAttribute("pasazerowie", pasazerRepository.findAll());
        model.addAttribute("bilety", biletRepository.findAll());
        model.addAttribute("loty", lotRepository.findAll());
        model.addAttribute("klasy", klasaPodrozyRepository.findAll());
        model.addAttribute("kraje", krajRepository.findAll());
        return "admin/klienci";
    }

    @PostMapping("/klienci/pasazer/dodaj")
    public String dodajPasazera(@RequestParam String imie,
                                @RequestParam String nazwisko,
                                @RequestParam String email,
                                @RequestParam String numerDokumentu,
                                @RequestParam String dataUrodzenia,
                                @RequestParam(required = false) String nrTelefonu,
                                @RequestParam String ulica,
                                @RequestParam String numerDomu,
                                @RequestParam String miasto,
                                @RequestParam(required = false) String kodPocztowy,
                                @RequestParam(defaultValue = "1") Integer krajId,
                                RedirectAttributes ra) {
        LocalDate birthDate;
        try {
            birthDate = LocalDate.parse(dataUrodzenia.trim());
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Nieprawidłowy format daty urodzenia.");
            return "redirect:/admin/klienci";
        }
        if (birthDate.isAfter(LocalDate.now())) {
            ra.addFlashAttribute("error", "Data urodzenia nie może być z przyszłości.");
            return "redirect:/admin/klienci";
        }
        if (pasazerRepository.findByEmail(email.trim()).isPresent()) {
            ra.addFlashAttribute("error", "Pasażer o podanym adresie e-mail już istnieje w bazie.");
            return "redirect:/admin/klienci";
        }

        try {
            Adres adres = new Adres();
            adres.setUlica(ulica.trim());
            adres.setNumerDomu(numerDomu.trim());
            adres.setMiasto(miasto.trim());
            adres.setIdPoczty(airlineLogicService.rozwiazLubUtworzPoczte(kodPocztowy, miasto, 1));
            adres.setIdKraju(airlineLogicService.rozwiazKrajId(krajId, 1));

            String cleanPhone = (nrTelefonu != null && !nrTelefonu.isBlank())
                    ? nrTelefonu.replaceAll("\\s+", "").substring(0, Math.min(nrTelefonu.replaceAll("\\s+", "").length(), 15))
                    : null;

            Pasazer p = new Pasazer();
            p.setImie(imie.trim());
            p.setNazwisko(nazwisko.trim());
            p.setEmail(email.trim());
            p.setNumerDokumentu(numerDokumentu.trim());
            p.setDataUrodzenia(birthDate);
            p.setNrTelefonu(cleanPhone);
            p.setAdres(adres);
            pasazerRepository.save(p);
            ra.addFlashAttribute("success", "Zarejestrowano pasażera: " + p.getImie() + " " + p.getNazwisko() + ".");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "Nie udało się dodać pasażera (sprawdź unikalność numeru dokumentu).");
        }
        return "redirect:/admin/klienci";
    }

    @PostMapping("/klienci/bilet/edytuj/{id}")
    public String edytujBiletPrzezAdmina(@PathVariable Integer id,
                                         @RequestParam Integer lotId,
                                         @RequestParam Integer klasaId,
                                         @RequestParam String nrMiejsca,
                                         @RequestParam BigDecimal cena,
                                         RedirectAttributes ra) {
        Bilet bilet = biletRepository.findById(id).orElseThrow();
        String miejsceUpper = nrMiejsca.trim().toUpperCase();

        if (cena == null || cena.compareTo(BigDecimal.ZERO) <= 0) {
            ra.addFlashAttribute("error", "Cena biletu musi być większa od zera.");
            return "redirect:/admin/klienci";
        }

        Lot docelowyLot = lotRepository.findById(lotId).orElseThrow();
        String bladMiejsca = airlineLogicService.walidujWyborMiejsca(
                docelowyLot, klasaId, miejsceUpper, biletRepository.findByLotId(lotId), id);
        if (bladMiejsca != null) {
            ra.addFlashAttribute("error", bladMiejsca);
            return "redirect:/admin/klienci";
        }

        bilet.setLot(docelowyLot);
        bilet.setKlasaPodrozy(klasaPodrozyRepository.findById(klasaId).orElseThrow());
        bilet.setNrMiejsca(miejsceUpper);
        bilet.setCena(cena);
        biletRepository.save(bilet);

        ra.addFlashAttribute("success", "Zaktualizowano rezerwację #" + id + " dla pasażera " + bilet.getPasazer().getImie() + " " + bilet.getPasazer().getNazwisko() + " (zmiany są od razu widoczne w jego panelu).");
        return "redirect:/admin/klienci";
    }

    @PostMapping("/klienci/bilet/usun/{id}")
    public String anulujBiletPrzezAdmina(@PathVariable Integer id, RedirectAttributes ra) {
        biletRepository.deleteById(id);
        ra.addFlashAttribute("success", "Rezerwacja #" + id + " została anulowana i usunięta.");
        return "redirect:/admin/klienci";
    }

    // 5. MODUŁ TARYF I KLAS PODRÓŻY
    @GetMapping("/taryfy")
    public String taryfy(Model model) {
        Cennik cennik = airlineLogicService.pobierzCennik();
        model.addAttribute("klasy", klasaPodrozyRepository.findAll());
        model.addAttribute("stawkaBazowa", cennik.getStawkaBazowa());
        model.addAttribute("stawkaZaKm", cennik.getStawkaZaKm());
        model.addAttribute("mnoznikBusiness", cennik.getMnoznikBusiness());
        return "admin/taryfy";
    }

    @PostMapping("/taryfy/cennik")
    public String aktualizujCennik(@RequestParam double stawkaBazowa,
                                   @RequestParam double stawkaZaKm,
                                   @RequestParam double mnoznikBusiness,
                                   RedirectAttributes ra) {
        if (stawkaBazowa < 0 || stawkaZaKm < 0 || mnoznikBusiness < 1.0) {
            ra.addFlashAttribute("error", "Nieprawidłowe stawki (opłata i stawka za km ≥ 0, mnożnik Business ≥ 1.0).");
            return "redirect:/admin/taryfy";
        }
        airlineLogicService.zapiszCennik(stawkaBazowa, stawkaZaKm, mnoznikBusiness);
        ra.addFlashAttribute("success", "Zaktualizowano i zapisano w bazie globalne stawki taryfowe.");
        return "redirect:/admin/taryfy";
    }

    @PostMapping("/taryfy/klasa/{id}")
    public String edytujKlase(@PathVariable Integer id,
                              @RequestParam Integer bagazKg,
                              @RequestParam String posilek,
                              RedirectAttributes ra) {
        KlasaPodrozy k = klasaPodrozyRepository.findById(id).orElseThrow();
        k.setMaksymalnyBagazKg(bagazKg);
        k.setCzyPosilekWCenie(posilek);
        klasaPodrozyRepository.save(k);
        ra.addFlashAttribute("success", "Zaktualizowano warunki klasy " + k.getNazwa() + ".");
        return "redirect:/admin/taryfy";
    }

    @PostMapping("/flota/typ/dodaj")
    public String dodajTypSamolotu(@RequestParam String producent,
                                   @RequestParam String modelSamolotu,
                                   @RequestParam Integer predkoscPrzelotowa,
                                   @RequestParam Integer zasiegKm,
                                   @RequestParam Integer wymaganaZaloga,
                                   @RequestParam Integer miejscaEconomy,
                                   @RequestParam Integer miejscaBusiness,
                                   RedirectAttributes ra) {
        try {
            TypSamolotu typ = new TypSamolotu();
            typ.setProducent(producent.trim());
            typ.setModel(modelSamolotu.trim());
            typ.setPredkoscPrzelotowa(predkoscPrzelotowa);
            typ.setZasiegKm(zasiegKm);
            typ.setWymaganaZaloga(wymaganaZaloga);
            TypSamolotu zapisanyTyp = typSamolotuRepository.save(typ);

            if (miejscaEconomy != null && miejscaEconomy > 0) {
                KonfiguracjaMiejsc kmEco = new KonfiguracjaMiejsc();
                kmEco.setIdTypu(zapisanyTyp.getId());
                kmEco.setIdKlasy(1); // 1 = Economy
                kmEco.setLiczbaMiejsc(miejscaEconomy);
                konfiguracjaMiejscRepository.save(kmEco);
            }
            if (miejscaBusiness != null && miejscaBusiness > 0) {
                KonfiguracjaMiejsc kmBus = new KonfiguracjaMiejsc();
                kmBus.setIdTypu(zapisanyTyp.getId());
                kmBus.setIdKlasy(2); // 2 = Business
                kmBus.setLiczbaMiejsc(miejscaBusiness);
                konfiguracjaMiejscRepository.save(kmBus);
            }

            ra.addFlashAttribute("success", "Dodano nowy typ samolotu: " + typ.getProducent() + " " + typ.getModel()
                    + " (zasięg " + zasiegKm + " km, miejsc: " + (miejscaEconomy + miejscaBusiness) + ").");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Błąd dodawania typu samolotu: " + e.getMessage());
        }
        return "redirect:/admin/flota";
    }

    // --- MODUŁ ZAŁOGI I KADR (/admin/zaloga) ---
    @GetMapping("/zaloga")
    public String zaloga(Model model) {
        model.addAttribute("pracownicy", pracownikRepository.findAll());
        model.addAttribute("stanowiska", stanowiskoRepository.findAll());
        model.addAttribute("kraje", krajRepository.findAll());
        return "admin/zaloga";
    }

    @PostMapping("/zaloga/dodaj")
    public String dodajPracownika(@RequestParam String imie,
                                  @RequestParam String nazwisko,
                                  @RequestParam(required = false) String pesel,
                                  @RequestParam(required = false) String dataUrodzenia,
                                  @RequestParam(required = false) String nrLicencji,
                                  @RequestParam Integer stanowiskoId,
                                  @RequestParam String miasto,
                                  @RequestParam String ulica,
                                  @RequestParam String numerDomu,
                                  @RequestParam(required = false) String kodPocztowy,
                                  @RequestParam(defaultValue = "1") Integer krajId,
                                  RedirectAttributes ra) {
        Optional<Stanowisko> stanowiskoOpt = stanowiskoRepository.findById(stanowiskoId);
        if (stanowiskoOpt.isEmpty()) {
            ra.addFlashAttribute("error", "Wybrane stanowisko nie istnieje.");
            return "redirect:/admin/zaloga";
        }

        ValidationResult validation = crewValidationService.walidujNowegoPracownika(
                imie, nazwisko, pesel, dataUrodzenia, nrLicencji,
                stanowiskoOpt.get(), miasto, ulica, numerDomu, LocalDate.now()
        );
        if (!validation.valid()) {
            ra.addFlashAttribute("error", validation.errorMessage());
            return "redirect:/admin/zaloga";
        }

        if (validation.normalizedPesel() != null
                && pracownikRepository.findByPesel(validation.normalizedPesel()).isPresent()) {
            ra.addFlashAttribute("error", "Pracownik o podanym numerze PESEL już istnieje w bazie.");
            return "redirect:/admin/zaloga";
        }

        if (validation.normalizedLicense() != null
                && pracownikRepository.findByNrLicencjiLotniczejIgnoreCase(validation.normalizedLicense()).isPresent()) {
            ra.addFlashAttribute("error", "Pracownik o podanym numerze licencji lotniczej już istnieje w bazie.");
            return "redirect:/admin/zaloga";
        }

        try {
            Adres adres = new Adres();
            adres.setMiasto(miasto.trim());
            adres.setUlica(ulica.trim());
            adres.setNumerDomu(numerDomu.trim());
            adres.setIdPoczty(airlineLogicService.rozwiazLubUtworzPoczte(kodPocztowy, miasto, 1));
            adres.setIdKraju(airlineLogicService.rozwiazKrajId(krajId, 1));

            Pracownik p = new Pracownik();
            p.setImie(imie.trim());
            p.setNazwisko(nazwisko.trim());
            p.setPesel(validation.normalizedPesel());
            p.setDataUrodzenia(validation.resolvedBirthDate());
            p.setNrLicencjiLotniczej(validation.normalizedLicense());
            p.setAdres(adres);

            Pracownik zapisany = pracownikRepository.save(p);

            Zatrudnienie z = new Zatrudnienie();
            z.setIdPracownika(zapisany.getId());
            z.setIdStanowiska(stanowiskoId);
            z.setDataOd(LocalDate.now());
            zatrudnienieRepository.save(z);

            ra.addFlashAttribute("success", "Dodano nowego członka załogi: " + p.getImie() + " " + p.getNazwisko() + ".");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Błąd dodawania pracownika: " + e.getMessage());
        }
        return "redirect:/admin/zaloga";
    }

    public record PodsumowanieFinansoweLotu(Lot lot, long liczbaBiletow, BigDecimal przychod) {}

    public record AktywnyEtat(Pracownik pracownik, String stanowisko, BigDecimal wynagrodzenie) {}

    @GetMapping("/finanse")
    public String finanse(Model model) {
        List<Bilet> bilety = biletRepository.findAll();
        List<PrzegladTechniczny> przeglady = przegladRepository.findAll();
        List<Pracownik> pracownicy = pracownikRepository.findAll();

        BigDecimal przychodyBilety = bilety.stream()
                .map(Bilet::getCena)
                .filter(c -> c != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal przychodyBusiness = bilety.stream()
                .filter(b -> b.getKlasaPodrozy() != null && "Business".equalsIgnoreCase(b.getKlasaPodrozy().getNazwa()))
                .map(Bilet::getCena)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal przychodyEconomy = przychodyBilety.subtract(przychodyBusiness);

        Map<Lot, List<Bilet>> biletyWgLotow = bilety.stream()
                .filter(b -> b.getLot() != null)
                .collect(Collectors.groupingBy(Bilet::getLot));

        List<PodsumowanieFinansoweLotu> przychodyWgLotow = biletyWgLotow.entrySet().stream()
                .map(e -> new PodsumowanieFinansoweLotu(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().map(Bilet::getCena).reduce(BigDecimal.ZERO, BigDecimal::add)))
                .sorted(Comparator.comparing(PodsumowanieFinansoweLotu::przychod).reversed())
                .toList();

        BigDecimal kosztyPrzegladow = przeglady.stream()
                .map(PrzegladTechniczny::getKoszt)
                .filter(k -> k != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal kosztyPrzegladowWTrakcie = przeglady.stream()
                .filter(this::czyPrzegladAktywny)
                .map(PrzegladTechniczny::getKoszt)
                .filter(k -> k != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal kosztyPrzegladowZakonczone = kosztyPrzegladow.subtract(kosztyPrzegladowWTrakcie);

        List<AktywnyEtat> aktywneEtaty = new ArrayList<>();
        for (Pracownik p : pracownicy) {
            for (Zatrudnienie z : p.getZatrudnienia()) {
                if (z.getDataDo() == null && z.getStanowisko() != null && z.getStanowisko().getWynagrodzenie() != null) {
                    aktywneEtaty.add(new AktywnyEtat(p, z.getStanowisko().getNazwa(), z.getStanowisko().getWynagrodzenie()));
                }
            }
        }
        aktywneEtaty.sort(Comparator.comparing(AktywnyEtat::wynagrodzenie).reversed());

        BigDecimal kosztyWynagrodzen = aktywneEtaty.stream()
                .map(AktywnyEtat::wynagrodzenie)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal wydatkiLacznie = kosztyPrzegladow.add(kosztyWynagrodzen);
        BigDecimal bilans = przychodyBilety.subtract(wydatkiLacznie);

        model.addAttribute("liczbaBiletow", bilety.size());
        model.addAttribute("przychodyBilety", przychodyBilety);
        model.addAttribute("przychodyEconomy", przychodyEconomy);
        model.addAttribute("przychodyBusiness", przychodyBusiness);
        model.addAttribute("przychodyWgLotow", przychodyWgLotow);
        model.addAttribute("przeglady", przeglady);
        model.addAttribute("kosztyPrzegladow", kosztyPrzegladow);
        model.addAttribute("kosztyPrzegladowZakonczone", kosztyPrzegladowZakonczone);
        model.addAttribute("kosztyPrzegladowWTrakcie", kosztyPrzegladowWTrakcie);
        model.addAttribute("aktywneEtaty", aktywneEtaty);
        model.addAttribute("kosztyWynagrodzen", kosztyWynagrodzen);
        model.addAttribute("wydatkiLacznie", wydatkiLacznie);
        model.addAttribute("bilans", bilans);
        model.addAttribute("stanowiska", stanowiskoRepository.findAll());
        return "admin/finanse";
    }

    @PostMapping("/finanse/stanowisko/{id}")
    public String edytujWynagrodzenieStanowiska(@PathVariable Integer id,
                                                @RequestParam BigDecimal wynagrodzenie,
                                                RedirectAttributes ra) {
        if (wynagrodzenie == null || wynagrodzenie.compareTo(BigDecimal.ZERO) <= 0) {
            ra.addFlashAttribute("error", "Wynagrodzenie bazowe musi być większe od zera.");
            return "redirect:/admin/finanse";
        }
        Stanowisko st = stanowiskoRepository.findById(id).orElse(null);
        if (st == null) {
            ra.addFlashAttribute("error", "Wybrane stanowisko nie istnieje.");
            return "redirect:/admin/finanse";
        }
        st.setWynagrodzenie(wynagrodzenie);
        stanowiskoRepository.save(st);
        ra.addFlashAttribute("success", "Zaktualizowano wynagrodzenie dla stanowiska " + st.getNazwa() + ": " + wynagrodzenie + " PLN.");
        return "redirect:/admin/finanse";
    }

    @PostMapping("/zaloga/{id}/stanowisko")
    public String zmienStanowiskoPracownika(@PathVariable Integer id,
                                             @RequestParam Integer noweStanowiskoId,
                                             @RequestParam(required = false) String nrLicencji,
                                             RedirectAttributes ra) {
        Pracownik pracownik = pracownikRepository.findById(id).orElse(null);
        Stanowisko noweStanowisko = stanowiskoRepository.findById(noweStanowiskoId).orElse(null);
        if (pracownik == null || noweStanowisko == null) {
            ra.addFlashAttribute("error", "Nie znaleziono pracownika lub wybranego stanowiska.");
            return "redirect:/admin/zaloga";
        }

        List<Zatrudnienie> aktywne = zatrudnienieRepository.findByIdPracownika(id).stream()
                .filter(z -> z.getDataDo() == null)
                .toList();
        if (aktywne.stream().anyMatch(z -> z.getIdStanowiska().equals(noweStanowiskoId))) {
            ra.addFlashAttribute("error", "Pracownik jest już zatrudniony na tym stanowisku.");
            return "redirect:/admin/zaloga";
        }

        boolean nowaLicencjaPodana = nrLicencji != null && !nrLicencji.isBlank();
        String efektywnaLicencja = nowaLicencjaPodana
                ? nrLicencji.trim().toUpperCase()
                : pracownik.getNrLicencjiLotniczej();

        if (nowaLicencjaPodana) {
            Optional<Pracownik> konflikt = pracownikRepository.findByNrLicencjiLotniczejIgnoreCase(efektywnaLicencja);
            if (konflikt.isPresent() && !konflikt.get().getId().equals(id)) {
                ra.addFlashAttribute("error", "Podany numer licencji lotniczej należy już do innego pracownika.");
                return "redirect:/admin/zaloga";
            }
        }

        Optional<String> licError = crewValidationService.walidujLicencje(efektywnaLicencja, noweStanowisko.getNazwa());
        if (licError.isPresent()) {
            ra.addFlashAttribute("error", licError.get());
            return "redirect:/admin/zaloga";
        }

        LocalDate today = LocalDate.now();
        if (zatrudnienieRepository.existsById(new Zatrudnienie.ZatrudnienieId(id, noweStanowiskoId, today))) {
            ra.addFlashAttribute("error", "Pracownik miał już przypisane to stanowisko w dniu dzisiejszym.");
            return "redirect:/admin/zaloga";
        }

        transactionTemplate.executeWithoutResult(status -> {
            for (Zatrudnienie z : aktywne) {
                z.setDataDo(today.isBefore(z.getDataOd()) ? z.getDataOd() : today);
            }
            zatrudnienieRepository.saveAll(aktywne);

            Zatrudnienie nowe = new Zatrudnienie();
            nowe.setIdPracownika(id);
            nowe.setIdStanowiska(noweStanowiskoId);
            nowe.setDataOd(today);
            nowe.setDataDo(null);
            zatrudnienieRepository.save(nowe);

            if (nowaLicencjaPodana) {
                pracownik.setNrLicencjiLotniczej(efektywnaLicencja);
                pracownikRepository.save(pracownik);
            }
        });

        ra.addFlashAttribute("success", "Zmieniono stanowisko pracownika " + pracownik.getImie() + " "
                + pracownik.getNazwisko() + " na: " + noweStanowisko.getNazwa() + ".");
        return "redirect:/admin/zaloga";
    }

    @PostMapping("/zaloga/usun/{id}")
    public String usunPracownika(@PathVariable Integer id, RedirectAttributes ra) {
        if (!lotRepository.findByZalogaIdOrderByPlanowanyOdlotAsc(id).isEmpty()) {
            ra.addFlashAttribute("error", "Nie można usunąć pracownika, ponieważ jest przypisany do obsady lotów.");
            return "redirect:/admin/zaloga";
        }
        try {
            transactionTemplate.executeWithoutResult(status -> {
                zatrudnienieRepository.deleteAll(zatrudnienieRepository.findByIdPracownika(id));
                pracownikRepository.deleteById(id);
                pracownikRepository.flush();
            });
            ra.addFlashAttribute("success", "Usunięto pracownika z bazy kadr.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Nie można usunąć pracownika, ponieważ jest powiązany z innymi rekordami.");
        }
        return "redirect:/admin/zaloga";
    }
}