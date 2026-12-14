package pl.pw.bada.airline;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import pl.pw.bada.airline.config.CustomUserDetailsService;
import pl.pw.bada.airline.config.GlobalModelAttributes;
import pl.pw.bada.airline.controller.AdminController;
import pl.pw.bada.airline.controller.CrewController;
import pl.pw.bada.airline.controller.HomeController;
import pl.pw.bada.airline.model.Bilet;
import pl.pw.bada.airline.model.Lot;
import pl.pw.bada.airline.model.Pasazer;
import pl.pw.bada.airline.model.Pracownik;
import pl.pw.bada.airline.repository.BiletRepository;
import pl.pw.bada.airline.repository.LotRepository;
import pl.pw.bada.airline.repository.PasazerRepository;
import pl.pw.bada.airline.repository.PracownikRepository;
import pl.pw.bada.airline.service.AirlineLogicService;
import pl.pw.bada.airline.service.AirlineLogicService.PolaczenieZPrzesiadka;
import pl.pw.bada.airline.service.CrewValidationService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AirlineFeaturesTests {

    @Autowired private CustomUserDetailsService userDetailsService;
    @Autowired private AirlineLogicService airlineLogicService;
    @Autowired private LotRepository lotRepository;
    @Autowired private PracownikRepository pracownikRepository;
    @Autowired private PasazerRepository pasazerRepository;
    @Autowired private BiletRepository biletRepository;
    @Autowired private HomeController homeController;
    @Autowired private CrewController crewController;
    @Autowired private AdminController adminController;
    @Autowired private CrewValidationService crewValidationService;
    @Autowired private GlobalModelAttributes globalModelAttributes;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void crewLoginWorksWithPeselLicenseAndDemoAlias() {
        UserDetails byPesel = userDetailsService.loadUserByUsername("80051212345");
        assertTrue(byPesel.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CREW")));
        assertTrue(passwordEncoder.matches("zaloga123", byPesel.getPassword()));

        UserDetails byLicense = userDetailsService.loadUserByUsername("atpl-pl-1001");
        assertEquals("80051212345", byLicense.getUsername());
        assertTrue(byLicense.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CREW")));

        UserDetails byAlias = userDetailsService.loadUserByUsername("crew");
        assertEquals("80051212345", byAlias.getUsername());
        assertTrue(byAlias.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CREW")));
    }

    @Test
    void layoverSearchFindsSeededConnectionAndRejectsTooShortLayover() {
        List<Lot> allFlights = lotRepository.findAll();
        // Seeded: KRK (2) -> WAW (1) LO390 (09:30-10:25) + WAW (1) -> FRA (4) LO381 (12:00-13:55) => 95 min layover
        List<PolaczenieZPrzesiadka> results = airlineLogicService.szukajPolaczenZPrzesiadka(2, 4, LocalDate.of(2026, 11, 22), allFlights);
        assertFalse(results.isEmpty());
        PolaczenieZPrzesiadka first = results.get(0);
        assertEquals("LO390", first.lot1().getNumerLotu());
        assertEquals("LO381", first.lot2().getNumerLotu());
        assertEquals(95L, first.czasPrzesiadkiMin());
        assertEquals("WAW", first.lotniskoPrzesiadki().getKodIata());

        // Connection with < 45 min layover should be rejected
        Lot l1 = lotRepository.findById(4).orElseThrow();
        Lot l2 = lotRepository.findById(2).orElseThrow();
        Lot tooSoon = new Lot();
        tooSoon.setId(999);
        tooSoon.setTrasa(l2.getTrasa());
        tooSoon.setPlanowanyOdlot(l1.getPlanowanyPrzylot().plusMinutes(20));
        tooSoon.setPlanowanyPrzylot(l1.getPlanowanyPrzylot().plusMinutes(135));
        assertFalse(airlineLogicService.czyPoprawnaPrzesiadka(l1, tooSoon));
    }

    @Test
    void crewAndAircraftConflictDetectionAndAutoAssignment() {
        List<Lot> allFlights = lotRepository.findAllWithZaloga();
        List<Pracownik> allStaff = pracownikRepository.findAll();
        Lot lo381 = lotRepository.findById(2).orElseThrow(); // 2026-11-22 12:00-13:55, Samolot 3, Crew 1,2,3

        // Overlapping aircraft check
        Optional<Lot> aircraftConflict = airlineLogicService.znajdzKonfliktSamolotu(
                lo381.getSamolot().getId(),
                LocalDateTime.of(2026, 11, 22, 13, 0),
                LocalDateTime.of(2026, 11, 22, 15, 0),
                lo381.getTrasa(),
                null,
                allFlights);
        assertTrue(aircraftConflict.isPresent());
        assertEquals("LO381", aircraftConflict.get().getNumerLotu());

        // Overlapping crew check
        Pracownik kapitan = pracownikRepository.findById(1).orElseThrow();
        List<String> crewConflicts = airlineLogicService.sprawdzKonfliktyZalogi(
                List.of(kapitan),
                LocalDateTime.of(2026, 11, 22, 13, 0),
                LocalDateTime.of(2026, 11, 22, 15, 0),
                lo381.getTrasa(),
                null,
                allFlights);
        assertFalse(crewConflicts.isEmpty());

        // Non-overlapping auto-assignment excludes Inzynier Obslugi (id=4)
        List<Pracownik> autoPicked = airlineLogicService.dobierzDostepnaZaloge(
                lo381.getSamolot().getTypSamolotu(),
                LocalDateTime.of(2026, 11, 25, 10, 0),
                LocalDateTime.of(2026, 11, 25, 12, 0),
                lo381.getTrasa(),
                null,
                allStaff,
                allFlights);
        assertEquals(3, autoPicked.size());
        assertTrue(autoPicked.stream().noneMatch(p -> p.getId().equals(4)));
    }

    @Test
    void ticketPriceReflectsAdminTariffs() {
        double origBase = AdminController.STAWKA_BAZOWA_PLN;
        double origKm = AdminController.STAWKA_ZA_KM_PLN;
        double origMult = AdminController.MNOZNIK_BUSINESS;
        try {
            AdminController.STAWKA_BAZOWA_PLN = 400.0;
            AdminController.STAWKA_ZA_KM_PLN = 0.50;
            AdminController.MNOZNIK_BUSINESS = 2.0;

            BigDecimal eco = airlineLogicService.obliczCeneBiletu(100, "Economy");
            BigDecimal biz = airlineLogicService.obliczCeneBiletu(100, "Business");
            assertEquals(0, new BigDecimal("450.00").compareTo(eco));
            assertEquals(0, new BigDecimal("900.00").compareTo(biz));
        } finally {
            AdminController.STAWKA_BAZOWA_PLN = origBase;
            AdminController.STAWKA_ZA_KM_PLN = origKm;
            AdminController.MNOZNIK_BUSINESS = origMult;
        }
    }

    @Test
    void passengerSelfEditProfileAndTicketWithOwnershipCheck() {
        UsernamePasswordAuthenticationToken janAuth = new UsernamePasswordAuthenticationToken(
                "jan.kowalski@example.com", "N/A", List.of(new SimpleGrantedAuthority("ROLE_PAX")));

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        homeController.edytujProfilPasazera(
                "Jan", "Kowalski-Nowy", "EA1234567", "1990-04-12", "+48 501 234 567",
                "Nowa", "7", "2", "Gdańsk", null, janAuth, ra);
        assertTrue(ra.getFlashAttributes().containsKey("success"));
        Pasazer updated = pasazerRepository.findByEmail("jan.kowalski@example.com").orElseThrow();
        assertEquals("Kowalski-Nowy", updated.getNazwisko());
        assertEquals("Gdańsk", updated.getAdres().getMiasto());

        // Bilet 4 belongs to Jan Kowalski on planned/in-progress? Let's test on a planned flight (lot 2)
        Lot plannedLot = lotRepository.findById(2).orElseThrow();
        homeController.kupBilet(plannedLot.getId(), 1, "10A", null, null, null, null, null, null, janAuth, new ConcurrentModel());
        Bilet jansNewTicket = biletRepository.findByLotId(plannedLot.getId()).stream()
                .filter(b -> "10A".equals(b.getNrMiejsca()))
                .findFirst()
                .orElseThrow();

        // Change seat to 02A (Business) and verify price recalculation
        RedirectAttributesModelMap editRa = new RedirectAttributesModelMap();
        String view = homeController.zapiszEdycjeBiletu(jansNewTicket.getId(), 2, "02A", janAuth, editRa, new ConcurrentModel());
        assertEquals("redirect:/pax/panel", view);
        Bilet edited = biletRepository.findById(jansNewTicket.getId()).orElseThrow();
        assertEquals("02A", edited.getNrMiejsca());
        assertEquals("Business", edited.getKlasaPodrozy().getNazwa());

        // Ownership protection: another passenger cannot cancel Jan's ticket
        UsernamePasswordAuthenticationToken annaAuth = new UsernamePasswordAuthenticationToken(
                "anna.nowak@example.com", "N/A", List.of(new SimpleGrantedAuthority("ROLE_PAX")));
        RedirectAttributesModelMap annaRa = new RedirectAttributesModelMap();
        homeController.anulujBiletPasazera(jansNewTicket.getId(), annaAuth, annaRa);
        assertTrue(annaRa.getFlashAttributes().containsKey("error"));
        assertTrue(biletRepository.findById(jansNewTicket.getId()).isPresent());
    }

    @Test
    void crewCanUpdateAssignedFlightStatusOnly() {
        UsernamePasswordAuthenticationToken crewAuth = new UsernamePasswordAuthenticationToken(
                "80051212345", "N/A", List.of(new SimpleGrantedAuthority("ROLE_CREW")));

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        crewController.aktualizujStatusLotu(2, "S", "G10", crewAuth, ra);
        assertTrue(ra.getFlashAttributes().containsKey("success"));
        Lot updated = lotRepository.findById(2).orElseThrow();
        assertEquals("S", updated.getStatusLotu());
        assertEquals("G10", updated.getBramka());

        // Crew member 4 is not assigned to flight 2
        UsernamePasswordAuthenticationToken otherCrewAuth = new UsernamePasswordAuthenticationToken(
                "85072511223", "N/A", List.of(new SimpleGrantedAuthority("ROLE_CREW")));
        RedirectAttributesModelMap raDenied = new RedirectAttributesModelMap();
        crewController.aktualizujStatusLotu(2, "L", "G10", otherCrewAuth, raDenied);
        assertTrue(raDenied.getFlashAttributes().containsKey("error"));
    }

    @Test
    void navbarDisplaysCrewFullNameInsteadOfPesel() {
        UsernamePasswordAuthenticationToken crewAuth = new UsernamePasswordAuthenticationToken(
                "80051212345", "N/A", List.of(new SimpleGrantedAuthority("ROLE_CREW")));
        assertEquals("Marek Zielinski", globalModelAttributes.navbarDisplayName(crewAuth));

        UsernamePasswordAuthenticationToken adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        assertEquals("admin", globalModelAttributes.navbarDisplayName(adminAuth));
    }

    @Test
    void peselValidationAndDateAutoResolution() {
        assertEquals(Optional.of(LocalDate.of(1985, 7, 25)),
                crewValidationService.wyodrebnijDateZPesel("85072511223"));
        assertEquals(Optional.of(LocalDate.of(2001, 3, 15)),
                crewValidationService.wyodrebnijDateZPesel("01231500017"));

        // Invalid checksum
        assertTrue(crewValidationService.wyodrebnijDateZPesel("85072511224").isEmpty());
        // Invalid calendar date (Feb 30, 1990 -> 9002300001x)
        assertTrue(crewValidationService.wyodrebnijDateZPesel("90023000015").isEmpty());
    }

    @Test
    void addPersonnelWithPeselAutoResolvesBirthDateAndRejectsMismatch() {
        RedirectAttributesModelMap okRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Adam", "Malysz", "92061000017", "", "ATPL-PL-9001",
                1, "Warszawa", "Lotnicza", "5", okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));
        Pracownik saved = pracownikRepository.findByPesel("92061000017").orElseThrow();
        assertEquals(LocalDate.of(1992, 6, 10), saved.getDataUrodzenia());

        // Mismatched birth date vs PESEL
        RedirectAttributesModelMap mismatchRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Jan", "Testowy", "01231500017", "1999-01-01", "CPL-PL-9002",
                2, "Warszawa", "Lotnicza", "6", mismatchRa);
        assertTrue(mismatchRa.getFlashAttributes().containsKey("error"));
        assertTrue(pracownikRepository.findByPesel("01231500017").isEmpty());

        // Duplicate PESEL rejected
        RedirectAttributesModelMap dupRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Kopia", "Testowa", "92061000017", "1992-06-10", "ATPL-PL-9003",
                1, "Warszawa", "Lotnicza", "7", dupRa);
        assertTrue(dupRa.getFlashAttributes().containsKey("error"));
    }

    @Test
    void foreignPersonnelWithoutPeselCanBeHiredAndLogInWithLicense() {
        RedirectAttributesModelMap ra1 = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Hans", "Mueller", "", "1991-05-20", "ATPL-DE-4001",
                1, "Frankfurt", "Flughafenstrasse", "12", ra1);
        assertTrue(ra1.getFlashAttributes().containsKey("success"));

        RedirectAttributesModelMap ra2 = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Emily", "Clark", null, "1998-09-14", "CC-GB-5002",
                3, "Londyn", "Heathrow Way", "8", ra2);
        assertTrue(ra2.getFlashAttributes().containsKey("success"));

        Pracownik hans = pracownikRepository.findByNrLicencjiLotniczejIgnoreCase("ATPL-DE-4001").orElseThrow();
        assertNull(hans.getPesel());
        Pracownik emily = pracownikRepository.findByNrLicencjiLotniczejIgnoreCase("CC-GB-5002").orElseThrow();
        assertNull(emily.getPesel());

        UserDetails hansDetails = userDetailsService.loadUserByUsername("atpl-de-4001");
        assertEquals("ATPL-DE-4001", hansDetails.getUsername());
        assertTrue(hansDetails.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CREW")));

        UsernamePasswordAuthenticationToken hansAuth = new UsernamePasswordAuthenticationToken(
                hansDetails.getUsername(), "N/A", hansDetails.getAuthorities());
        assertEquals("Hans Mueller", globalModelAttributes.navbarDisplayName(hansAuth));
        ConcurrentModel crewModel = new ConcurrentModel();
        assertEquals("crew/panel", crewController.panel(hansAuth, crewModel));
        assertEquals("Hans", ((Pracownik) crewModel.getAttribute("pracownik")).getImie());
    }

    @Test
    void flightLicenseAndAgeConstraintsEnforced() {
        // Kapitan without license -> rejected
        RedirectAttributesModelMap raNoLic = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Piotr", "Bezlicencji", null, "1985-01-10", "", 1, "Warszawa", "Lotnicza", "1", raNoLic);
        assertTrue(raNoLic.getFlashAttributes().containsKey("error"));

        // Kapitan with CPL instead of ATPL -> rejected
        RedirectAttributesModelMap raWrongPrefix = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Piotr", "Zlytyp", null, "1985-01-10", "CPL-PL-9999", 1, "Warszawa", "Lotnicza", "1", raWrongPrefix);
        assertTrue(raWrongPrefix.getFlashAttributes().containsKey("error"));

        // Kapitan age 20 (< 21) -> rejected
        String dob20 = LocalDate.now().minusYears(20).toString();
        RedirectAttributesModelMap raTooYoung = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Mlody", "Kapitan", null, dob20, "ATPL-PL-9101", 1, "Warszawa", "Lotnicza", "1", raTooYoung);
        assertTrue(raTooYoung.getFlashAttributes().containsKey("error"));

        // Kapitan age 66 (> 65) -> rejected
        String dob66 = LocalDate.now().minusYears(66).toString();
        RedirectAttributesModelMap raTooOld = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Stary", "Kapitan", null, dob66, "ATPL-PL-9102", 1, "Warszawa", "Lotnicza", "1", raTooOld);
        assertTrue(raTooOld.getFlashAttributes().containsKey("error"));

        // First Officer with MPL -> accepted
        RedirectAttributesModelMap raFo = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Lukas", "Weber", null, "1996-04-12", "MPL-DE-1234", 2, "Berlin", "Hauptstrasse", "3", raFo);
        assertTrue(raFo.getFlashAttributes().containsKey("success"));

        // Steward with ATPL -> rejected; Steward with CC -> accepted
        RedirectAttributesModelMap raStewardBad = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Anna", "Steward", null, "1997-02-15", "ATPL-PL-8888", 3, "Warszawa", "Prosta", "4", raStewardBad);
        assertTrue(raStewardBad.getFlashAttributes().containsKey("error"));

        RedirectAttributesModelMap raStewardOk = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Claire", "Dubois", null, "1997-02-15", "CC-FR-4321", 3, "Paryz", "Rue de Rivoli", "9", raStewardOk);
        assertTrue(raStewardOk.getFlashAttributes().containsKey("success"));

        // Inzynier without license -> accepted; with AML -> accepted; with INVALID -> rejected
        RedirectAttributesModelMap raEngNoLic = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Karol", "Mechanik", null, "1988-08-08", "", 4, "Warszawa", "Hangarowa", "2", raEngNoLic);
        assertTrue(raEngNoLic.getFlashAttributes().containsKey("success"));

        RedirectAttributesModelMap raEngAml = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Janusz", "Awionik", null, "1989-08-08", "AML-PL-7777", 4, "Warszawa", "Hangarowa", "3", raEngAml);
        assertTrue(raEngAml.getFlashAttributes().containsKey("success"));

        RedirectAttributesModelMap raEngBad = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Zly", "Mechanik", null, "1989-08-08", "INVALID", 4, "Warszawa", "Hangarowa", "4", raEngBad);
        assertTrue(raEngBad.getFlashAttributes().containsKey("error"));

        // Duplicate license rejected
        RedirectAttributesModelMap raDupLic = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Klon", "Awionik", null, "1990-01-01", "AML-PL-7777", 4, "Warszawa", "Hangarowa", "5", raDupLic);
        assertTrue(raDupLic.getFlashAttributes().containsKey("error"));
    }

    @Test
    void europeanDateFormatAcceptedAndInvalidDateRejected() {
        RedirectAttributesModelMap okRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Ewa", "Europejska", null, "20/05/1991", "CC-PL-6123",
                3, "Krakow", "Florianska", "10", okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));
        Pracownik saved = pracownikRepository.findByNrLicencjiLotniczejIgnoreCase("CC-PL-6123").orElseThrow();
        assertEquals(LocalDate.of(1991, 5, 20), saved.getDataUrodzenia());

        RedirectAttributesModelMap badRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Bledna", "Data", null, "31/02/1991", "CC-PL-6124",
                3, "Krakow", "Florianska", "11", badRa);
        assertTrue(badRa.getFlashAttributes().containsKey("error"));
        assertTrue(pracownikRepository.findByNrLicencjiLotniczejIgnoreCase("CC-PL-6124").isEmpty());
    }
}
