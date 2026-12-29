package pl.pw.bada.airline.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pl.pw.bada.airline.model.Adres;
import pl.pw.bada.airline.model.Lot;
import pl.pw.bada.airline.model.Pracownik;
import pl.pw.bada.airline.model.Zatrudnienie;
import pl.pw.bada.airline.repository.BiletRepository;
import pl.pw.bada.airline.repository.KrajRepository;
import pl.pw.bada.airline.repository.LotRepository;
import pl.pw.bada.airline.repository.PracownikRepository;
import pl.pw.bada.airline.repository.SamolotRepository;
import pl.pw.bada.airline.service.AirlineLogicService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/crew")
public class CrewController {

    private static final Set<String> DOZWOLONE_STATUSY = Set.of("P", "T", "L", "S", "O");

    private final PracownikRepository pracownikRepository;
    private final LotRepository lotRepository;
    private final BiletRepository biletRepository;
    private final SamolotRepository samolotRepository;
    private final KrajRepository krajRepository;
    private final AirlineLogicService airlineLogicService;

    public CrewController(PracownikRepository pracownikRepository,
                          LotRepository lotRepository,
                          BiletRepository biletRepository,
                          SamolotRepository samolotRepository,
                          KrajRepository krajRepository,
                          AirlineLogicService airlineLogicService) {
        this.pracownikRepository = pracownikRepository;
        this.lotRepository = lotRepository;
        this.biletRepository = biletRepository;
        this.samolotRepository = samolotRepository;
        this.krajRepository = krajRepository;
        this.airlineLogicService = airlineLogicService;
    }

    private Pracownik znajdzZalogowanegoPracownika(Authentication auth) {
        return pracownikRepository.findByPesel(auth.getName())
                .or(() -> pracownikRepository.findByNrLicencjiLotniczejIgnoreCase(auth.getName()))
                .orElseThrow(() -> new IllegalArgumentException("Nie znaleziono pracownika"));
    }

    @GetMapping("/panel")
    public String panel(Authentication auth, Model model) {
        Pracownik pracownik = znajdzZalogowanegoPracownika(auth);

        List<Lot> przypisaneLoty = lotRepository.findByZalogaIdOrderByPlanowanyOdlotAsc(pracownik.getId());
        Map<Integer, Integer> liczbaPasazerow = new HashMap<>();
        for (Lot lot : przypisaneLoty) {
            liczbaPasazerow.put(lot.getId(), biletRepository.findByLotId(lot.getId()).size());
        }

        long nadchodzaceLoty = przypisaneLoty.stream()
                .filter(l -> !"L".equalsIgnoreCase(l.getStatusLotu()) && !"O".equalsIgnoreCase(l.getStatusLotu()))
                .count();
        long zrealizowaneLoty = przypisaneLoty.stream()
                .filter(l -> "L".equalsIgnoreCase(l.getStatusLotu()))
                .count();
        long lacznyCzasMin = przypisaneLoty.stream()
                .mapToLong(l -> l.getTrasa() != null && l.getTrasa().getStandardowyCzasLotu() != null
                        ? l.getTrasa().getStandardowyCzasLotu() : 0)
                .sum();

        Zatrudnienie aktywneZatrudnienie = pracownik.getZatrudnienia().stream()
                .filter(z -> z.getDataDo() == null)
                .findFirst()
                .orElse(null);

        model.addAttribute("pracownik", pracownik);
        model.addAttribute("przypisaneLoty", przypisaneLoty);
        model.addAttribute("liczbaPasazerow", liczbaPasazerow);
        model.addAttribute("liczbaLotow", przypisaneLoty.size());
        model.addAttribute("nadchodzaceLoty", nadchodzaceLoty);
        model.addAttribute("zrealizowaneLoty", zrealizowaneLoty);
        model.addAttribute("lacznyCzasMin", lacznyCzasMin);
        model.addAttribute("aktywneZatrudnienie", aktywneZatrudnienie);
        model.addAttribute("kraje", krajRepository.findAll());
        return "crew/panel";
    }

    @PostMapping("/lot/{id}/status")
    public String aktualizujStatusLotu(@PathVariable Integer id,
                                       @RequestParam String statusLotu,
                                       @RequestParam(required = false) String bramka,
                                       Authentication auth,
                                       RedirectAttributes ra) {
        Pracownik pracownik = znajdzZalogowanegoPracownika(auth);
        Lot lot = lotRepository.findById(id).orElseThrow();

        boolean przypisany = lot.getZaloga().stream()
                .anyMatch(z -> z.getId().equals(pracownik.getId()));
        if (!przypisany) {
            ra.addFlashAttribute("error", "Nie możesz zmienić statusu lotu, do którego nie jesteś przypisany.");
            return "redirect:/crew/panel";
        }

        String statusUpper = statusLotu == null ? "" : statusLotu.trim().toUpperCase();
        if (!DOZWOLONE_STATUSY.contains(statusUpper)) {
            ra.addFlashAttribute("error", "Nieprawidłowy status lotu.");
            return "redirect:/crew/panel";
        }

        if ("T".equals(statusUpper)) {
            String bladR5 = airlineLogicService.walidujZalogeDoStartu(lot.getZaloga());
            if (bladR5 != null) {
                ra.addFlashAttribute("error", bladR5);
                return "redirect:/crew/panel";
            }
        }

        String poprzedniStatus = lot.getStatusLotu();
        double dodanyNalot = airlineLogicService.zastosujZmianeStatusuLotu(lot, poprzedniStatus, statusUpper);
        if (dodanyNalot > 0) {
            samolotRepository.save(lot.getSamolot());
        }
        lot.setBramka(bramka != null && !bramka.isBlank() ? bramka.trim().toUpperCase() : null);
        lotRepository.save(lot);

        String msg = "Zaktualizowano status lotu " + lot.getNumerLotu() + " na: " + statusUpper;
        if (dodanyNalot > 0) {
            msg += " (+" + dodanyNalot + " h nalotu dla " + lot.getSamolot().getNumerRejestracyjny() + ")";
        }
        ra.addFlashAttribute("success", msg + ".");
        return "redirect:/crew/panel";
    }

    @PostMapping("/profil")
    public String aktualizujProfil(@RequestParam String miasto,
                                   @RequestParam String ulica,
                                   @RequestParam String numerDomu,
                                   @RequestParam(required = false) String numerMieszkania,
                                   @RequestParam(required = false) String kodPocztowy,
                                   @RequestParam(required = false) Integer krajId,
                                   Authentication auth,
                                   RedirectAttributes ra) {
        Pracownik pracownik = znajdzZalogowanegoPracownika(auth);
        Adres adres = pracownik.getAdres();
        if (adres == null) {
            adres = new Adres();
            adres.setIdPoczty(1);
            adres.setIdKraju(1);
            pracownik.setAdres(adres);
        }

        adres.setMiasto(miasto.trim());
        adres.setUlica(ulica.trim());
        adres.setNumerDomu(numerDomu.trim());
        adres.setNumerMieszkania(numerMieszkania != null && !numerMieszkania.isBlank() ? numerMieszkania.trim() : null);
        adres.setIdPoczty(airlineLogicService.rozwiazLubUtworzPoczte(kodPocztowy, miasto, adres.getIdPoczty()));
        adres.setIdKraju(airlineLogicService.rozwiazKrajId(krajId, adres.getIdKraju()));
        pracownikRepository.save(pracownik);

        ra.addFlashAttribute("success", "Zaktualizowano Twoje dane adresowe.");
        return "redirect:/crew/panel";
    }
}
