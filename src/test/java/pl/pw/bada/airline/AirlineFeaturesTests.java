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
import pl.pw.bada.airline.model.Cennik;
import pl.pw.bada.airline.model.KonfiguracjaMiejsc;
import pl.pw.bada.airline.model.Lot;
import pl.pw.bada.airline.model.Lotnisko;
import pl.pw.bada.airline.model.Pasazer;
import pl.pw.bada.airline.model.Pracownik;
import pl.pw.bada.airline.model.PrzegladTechniczny;
import pl.pw.bada.airline.model.Samolot;
import pl.pw.bada.airline.model.Stanowisko;
import pl.pw.bada.airline.model.Trasa;
import pl.pw.bada.airline.model.TypSamolotu;
import pl.pw.bada.airline.model.Zatrudnienie;
import pl.pw.bada.airline.repository.BiletRepository;
import pl.pw.bada.airline.repository.CennikRepository;
import pl.pw.bada.airline.repository.KonfiguracjaMiejscRepository;
import pl.pw.bada.airline.repository.LotRepository;
import pl.pw.bada.airline.repository.LotniskoRepository;
import pl.pw.bada.airline.repository.PasazerRepository;
import pl.pw.bada.airline.repository.PocztaRepository;
import pl.pw.bada.airline.repository.PracownikRepository;
import pl.pw.bada.airline.repository.PrzegladTechnicznyRepository;
import pl.pw.bada.airline.repository.SamolotRepository;
import pl.pw.bada.airline.repository.StanowiskoRepository;
import pl.pw.bada.airline.repository.TrasaRepository;
import pl.pw.bada.airline.repository.TypSamolotuRepository;
import pl.pw.bada.airline.repository.ZatrudnienieRepository;
import pl.pw.bada.airline.service.AirlineLogicService;
import pl.pw.bada.airline.service.AirlineLogicService.PolaczenieZPrzesiadka;
import pl.pw.bada.airline.service.AirlineLogicService.RzadMiejsc;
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
    @Autowired private CennikRepository cennikRepository;
    @Autowired private PrzegladTechnicznyRepository przegladRepository;
    @Autowired private SamolotRepository samolotRepository;
    @Autowired private TypSamolotuRepository typSamolotuRepository;
    @Autowired private KonfiguracjaMiejscRepository konfiguracjaMiejscRepository;
    @Autowired private PocztaRepository pocztaRepository;
    @Autowired private StanowiskoRepository stanowiskoRepository;
    @Autowired private ZatrudnienieRepository zatrudnienieRepository;
    @Autowired private TrasaRepository trasaRepository;
    @Autowired private LotniskoRepository lotniskoRepository;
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
        RedirectAttributesModelMap badRa = new RedirectAttributesModelMap();
        adminController.aktualizujCennik(400.0, 0.50, 0.5, badRa);
        assertTrue(badRa.getFlashAttributes().containsKey("error"));

        RedirectAttributesModelMap okRa = new RedirectAttributesModelMap();
        adminController.aktualizujCennik(400.0, 0.50, 2.0, okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));

        Cennik saved = cennikRepository.findById(1).orElseThrow();
        assertEquals(400.0, saved.getStawkaBazowa(), 0.001);
        assertEquals(0.50, saved.getStawkaZaKm(), 0.001);
        assertEquals(2.0, saved.getMnoznikBusiness(), 0.001);

        BigDecimal eco = airlineLogicService.obliczCeneBiletu(100, "Economy");
        BigDecimal biz = airlineLogicService.obliczCeneBiletu(100, "Business");
        assertEquals(0, new BigDecimal("450.00").compareTo(eco));
        assertEquals(0, new BigDecimal("900.00").compareTo(biz));
    }

    @Test
    void passengerSelfEditProfileAndTicketWithOwnershipCheck() {
        UsernamePasswordAuthenticationToken janAuth = new UsernamePasswordAuthenticationToken(
                "jan.kowalski@example.com", "N/A", List.of(new SimpleGrantedAuthority("ROLE_PAX")));

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        homeController.edytujProfilPasazera(
                "Jan", "Kowalski-Nowy", "EA1234567", "1990-04-12", "+48 501 234 567",
                "Nowa", "7", "2", "Gdańsk", null, 1, null, janAuth, ra);
        assertTrue(ra.getFlashAttributes().containsKey("success"));
        Pasazer updated = pasazerRepository.findByEmail("jan.kowalski@example.com").orElseThrow();
        assertEquals("Kowalski-Nowy", updated.getNazwisko());
        assertEquals("Gdańsk", updated.getAdres().getMiasto());

        // Bilet 4 belongs to Jan Kowalski on planned/in-progress? Let's test on a planned flight (lot 2)
        Lot plannedLot = lotRepository.findById(2).orElseThrow();
        homeController.kupBilet(plannedLot.getId(), 1, "10A", null, null, null, null, null, null, janAuth, new RedirectAttributesModelMap(), new ConcurrentModel());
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
                1, "Warszawa", "Lotnicza", "5", null, 1, okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));
        Pracownik saved = pracownikRepository.findByPesel("92061000017").orElseThrow();
        assertEquals(LocalDate.of(1992, 6, 10), saved.getDataUrodzenia());

        // Mismatched birth date vs PESEL
        RedirectAttributesModelMap mismatchRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Jan", "Testowy", "01231500017", "1999-01-01", "CPL-PL-9002",
                2, "Warszawa", "Lotnicza", "6", null, 1, mismatchRa);
        assertTrue(mismatchRa.getFlashAttributes().containsKey("error"));
        assertTrue(pracownikRepository.findByPesel("01231500017").isEmpty());

        // Duplicate PESEL rejected
        RedirectAttributesModelMap dupRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Kopia", "Testowa", "92061000017", "1992-06-10", "ATPL-PL-9003",
                1, "Warszawa", "Lotnicza", "7", null, 1, dupRa);
        assertTrue(dupRa.getFlashAttributes().containsKey("error"));
    }

    @Test
    void foreignPersonnelWithoutPeselCanBeHiredAndLogInWithLicense() {
        RedirectAttributesModelMap ra1 = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Hans", "Mueller", "", "1991-05-20", "ATPL-DE-4001",
                1, "Frankfurt", "Flughafenstrasse", "12", null, 3, ra1);
        assertTrue(ra1.getFlashAttributes().containsKey("success"));

        RedirectAttributesModelMap ra2 = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Emily", "Clark", null, "1998-09-14", "CC-GB-5002",
                3, "Londyn", "Heathrow Way", "8", null, 2, ra2);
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
        adminController.dodajPracownika("Piotr", "Bezlicencji", null, "1985-01-10", "", 1, "Warszawa", "Lotnicza", "1", null, 1, raNoLic);
        assertTrue(raNoLic.getFlashAttributes().containsKey("error"));

        // Kapitan with CPL instead of ATPL -> rejected
        RedirectAttributesModelMap raWrongPrefix = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Piotr", "Zlytyp", null, "1985-01-10", "CPL-PL-9999", 1, "Warszawa", "Lotnicza", "1", null, 1, raWrongPrefix);
        assertTrue(raWrongPrefix.getFlashAttributes().containsKey("error"));

        // Kapitan age 20 (< 21) -> rejected
        String dob20 = LocalDate.now().minusYears(20).toString();
        RedirectAttributesModelMap raTooYoung = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Mlody", "Kapitan", null, dob20, "ATPL-PL-9101", 1, "Warszawa", "Lotnicza", "1", null, 1, raTooYoung);
        assertTrue(raTooYoung.getFlashAttributes().containsKey("error"));

        // Kapitan age 66 (> 65) -> rejected
        String dob66 = LocalDate.now().minusYears(66).toString();
        RedirectAttributesModelMap raTooOld = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Stary", "Kapitan", null, dob66, "ATPL-PL-9102", 1, "Warszawa", "Lotnicza", "1", null, 1, raTooOld);
        assertTrue(raTooOld.getFlashAttributes().containsKey("error"));

        // First Officer with MPL -> accepted
        RedirectAttributesModelMap raFo = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Lukas", "Weber", null, "1996-04-12", "MPL-DE-1234", 2, "Berlin", "Hauptstrasse", "3", null, 3, raFo);
        assertTrue(raFo.getFlashAttributes().containsKey("success"));

        // Steward with ATPL -> rejected; Steward with CC -> accepted
        RedirectAttributesModelMap raStewardBad = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Anna", "Steward", null, "1997-02-15", "ATPL-PL-8888", 3, "Warszawa", "Prosta", "4", null, 1, raStewardBad);
        assertTrue(raStewardBad.getFlashAttributes().containsKey("error"));

        RedirectAttributesModelMap raStewardOk = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Claire", "Dubois", null, "1997-02-15", "CC-FR-4321", 3, "Paryz", "Rue de Rivoli", "9", null, 4, raStewardOk);
        assertTrue(raStewardOk.getFlashAttributes().containsKey("success"));

        // Inzynier without license -> accepted; with AML -> accepted; with INVALID -> rejected
        RedirectAttributesModelMap raEngNoLic = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Karol", "Mechanik", null, "1988-08-08", "", 4, "Warszawa", "Hangarowa", "2", null, 1, raEngNoLic);
        assertTrue(raEngNoLic.getFlashAttributes().containsKey("success"));

        RedirectAttributesModelMap raEngAml = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Janusz", "Awionik", null, "1989-08-08", "AML-PL-7777", 4, "Warszawa", "Hangarowa", "3", null, 1, raEngAml);
        assertTrue(raEngAml.getFlashAttributes().containsKey("success"));

        RedirectAttributesModelMap raEngBad = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Zly", "Mechanik", null, "1989-08-08", "INVALID", 4, "Warszawa", "Hangarowa", "4", null, 1, raEngBad);
        assertTrue(raEngBad.getFlashAttributes().containsKey("error"));

        // Duplicate license rejected
        RedirectAttributesModelMap raDupLic = new RedirectAttributesModelMap();
        adminController.dodajPracownika("Klon", "Awionik", null, "1990-01-01", "AML-PL-7777", 4, "Warszawa", "Hangarowa", "5", null, 1, raDupLic);
        assertTrue(raDupLic.getFlashAttributes().containsKey("error"));
    }

    @Test
    void europeanDateFormatAcceptedAndInvalidDateRejected() {
        RedirectAttributesModelMap okRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Ewa", "Europejska", null, "20/05/1991", "CC-PL-6123",
                3, "Krakow", "Florianska", "10", null, 1, okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));
        Pracownik saved = pracownikRepository.findByNrLicencjiLotniczejIgnoreCase("CC-PL-6123").orElseThrow();
        assertEquals(LocalDate.of(1991, 5, 20), saved.getDataUrodzenia());

        RedirectAttributesModelMap badRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Bledna", "Data", null, "31/02/1991", "CC-PL-6124",
                3, "Krakow", "Florianska", "11", null, 1, badRa);
        assertTrue(badRa.getFlashAttributes().containsKey("error"));
        assertTrue(pracownikRepository.findByNrLicencjiLotniczejIgnoreCase("CC-PL-6124").isEmpty());
    }

    @Test
    void maintenanceReleaseWhenAircraftStatusChangedToActiveAndViaFinishEndpoint() {
        // Seeded SP-LVB (id=2) has status S and open inspection id=2
        RedirectAttributesModelMap statusRa = new RedirectAttributesModelMap();
        adminController.zmienStatusSamolotu(2, "A", statusRa);
        assertTrue(statusRa.getFlashAttributes().containsKey("success"));

        Samolot spLvb = samolotRepository.findById(2).orElseThrow();
        assertEquals("A", spLvb.getStatusTechniczny());
        PrzegladTechniczny inspekcja2 = przegladRepository.findById(2).orElseThrow();
        assertNotNull(inspekcja2.getDataZakonczenia());
        assertEquals("Pozytywny", inspekcja2.getWynikInspekcji());

        // Send SP-LVA (id=1) to maintenance, finish negatively (stays S), then add another and finish positively (returns to A)
        adminController.wyslijNaPrzeglad(1, 1, new BigDecimal("12000.00"), "Usterka klap", new RedirectAttributesModelMap());
        Samolot spLva = samolotRepository.findById(1).orElseThrow();
        assertEquals("S", spLva.getStatusTechniczny());

        PrzegladTechniczny neg = przegladRepository.findBySamolotId(1).stream()
                .filter(p -> p.getDataZakonczenia() == null)
                .findFirst().orElseThrow();
        adminController.zakonczPrzeglad(neg.getId(), "Negatywny", new RedirectAttributesModelMap());
        assertEquals("Negatywny", przegladRepository.findById(neg.getId()).orElseThrow().getWynikInspekcji());
        assertEquals("S", samolotRepository.findById(1).orElseThrow().getStatusTechniczny());

        adminController.wyslijNaPrzeglad(1, 1, new BigDecimal("5000.00"), "Poprawka", new RedirectAttributesModelMap());
        PrzegladTechniczny poz = przegladRepository.findBySamolotId(1).stream()
                .filter(p -> p.getDataZakonczenia() == null)
                .findFirst().orElseThrow();
        adminController.zakonczPrzeglad(poz.getId(), "Pozytywny", new RedirectAttributesModelMap());
        assertEquals("Pozytywny", przegladRepository.findById(poz.getId()).orElseThrow().getWynikInspekcji());
        assertNotNull(przegladRepository.findById(poz.getId()).orElseThrow().getDataZakonczenia());
        assertEquals("A", samolotRepository.findById(1).orElseThrow().getStatusTechniczny());
    }

    @Test
    void cyclicFlightCreationGeneratesExactWeeklySeriesAndRejectsEmptyDays() {
        long countBefore = lotRepository.count();

        // Empty days rejected
        RedirectAttributesModelMap emptyDaysRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO777", 2, 1, "2026-12-07T08:00", null, "G01",
                null, true, true, List.of(), 4, false, 60, null, emptyDaysRa);
        assertTrue(emptyDaysRa.getFlashAttributes().containsKey("error"));
        assertEquals(countBefore, lotRepository.count());

        // Mon (1) + Wed (3) for 4 weeks starting 2026-12-07 (Monday) -> exactly 8 flights
        RedirectAttributesModelMap okRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO778", 2, 1, "2026-12-07T08:00", null, "G01",
                null, true, true, List.of(1, 3), 4, false, 60, null, okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));
        assertEquals(countBefore + 8, lotRepository.count());

        List<Lot> created = lotRepository.findAll().stream()
                .filter(l -> "LO778".equals(l.getNumerLotu()))
                .toList();
        assertEquals(8, created.size());
        assertTrue(created.stream().allMatch(l ->
                l.getPlanowanyOdlot().getDayOfWeek().getValue() == 1 || l.getPlanowanyOdlot().getDayOfWeek().getValue() == 3));

        // Invalid period (<1 or >52) rejected
        RedirectAttributesModelMap badPeriodZero = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO779", 2, 1, "2026-12-07T08:00", null, "G01",
                null, true, true, List.of(1), 0, false, 60, null, badPeriodZero);
        assertTrue(badPeriodZero.getFlashAttributes().containsKey("error"));

        RedirectAttributesModelMap badPeriod53 = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO780", 2, 1, "2026-12-07T08:00", null, "G01",
                null, true, true, List.of(1), 53, false, 60, null, badPeriod53);
        assertTrue(badPeriod53.getFlashAttributes().containsKey("error"));

        // 2 weeks, 1 weekday (Friday = 5) -> 2 flights
        RedirectAttributesModelMap twoWeeksRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO781", 2, 1, "2026-12-07T14:00", null, "G02",
                null, true, true, List.of(5), 2, false, 60, null, twoWeeksRa);
        assertTrue(twoWeeksRa.getFlashAttributes().containsKey("success"));
        assertEquals(2, lotRepository.findAll().stream().filter(l -> "LO781".equals(l.getNumerLotu())).count());
    }

    @Test
    void flightFilteringWorksForAdminAndPassenger() {
        // Admin filters: date, flight number, aircraft reg, airport (matches dep OR arr), combined
        ConcurrentModel mDate = new ConcurrentModel();
        adminController.loty("2026-11-22", null, null, null, mDate);
        @SuppressWarnings("unchecked")
        List<Lot> byDate = (List<Lot>) mDate.getAttribute("loty");
        assertEquals(3, byDate.size());

        ConcurrentModel mNum = new ConcurrentModel();
        adminController.loty(null, "LO381", null, null, mNum);
        @SuppressWarnings("unchecked")
        List<Lot> byNum = (List<Lot>) mNum.getAttribute("loty");
        assertEquals(1, byNum.size());
        assertEquals("LO381", byNum.get(0).getNumerLotu());

        ConcurrentModel mPlane = new ConcurrentModel();
        adminController.loty(null, null, "SP-LNA", null, mPlane);
        @SuppressWarnings("unchecked")
        List<Lot> byPlane = (List<Lot>) mPlane.getAttribute("loty");
        assertEquals(1, byPlane.size());
        assertEquals("LO381", byPlane.get(0).getNumerLotu());

        ConcurrentModel mAirport = new ConcurrentModel();
        adminController.loty(null, null, null, 4, mAirport); // FRA is arrival of LO381
        @SuppressWarnings("unchecked")
        List<Lot> byAirport = (List<Lot>) mAirport.getAttribute("loty");
        assertEquals(1, byAirport.size());
        assertEquals("LO381", byAirport.get(0).getNumerLotu());

        // Passenger search (home & paxPanel): direct flights + layover toggle
        ConcurrentModel paxHomeWithLayover = new ConcurrentModel();
        homeController.home(2, 4, "2026-11-22", true, paxHomeWithLayover);
        assertTrue(((List<?>) paxHomeWithLayover.getAttribute("wynikiLotow")).isEmpty());
        assertFalse(((List<?>) paxHomeWithLayover.getAttribute("polaczeniaZPrzesiadka")).isEmpty());

        ConcurrentModel paxHomeNoLayover = new ConcurrentModel();
        homeController.home(2, 4, "2026-11-22", false, paxHomeNoLayover);
        assertTrue(((List<?>) paxHomeNoLayover.getAttribute("polaczeniaZPrzesiadka")).isEmpty());

        UsernamePasswordAuthenticationToken janAuth = new UsernamePasswordAuthenticationToken(
                "jan.kowalski@example.com", "N/A", List.of(new SimpleGrantedAuthority("ROLE_PAX")));
        ConcurrentModel paxPanelModel = new ConcurrentModel();
        homeController.paxPanel(1, 4, "2026-11-22", true, janAuth, paxPanelModel);
        @SuppressWarnings("unchecked")
        List<Lot> paxDirect = (List<Lot>) paxPanelModel.getAttribute("wynikiLotow");
        assertEquals(1, paxDirect.size());
        assertEquals("LO381", paxDirect.get(0).getNumerLotu());
    }

    @Test
    void aircraftRangeAndMaintenanceStatusBlockedOnAddAndEdit() {
        Lotnisko lax = new Lotnisko();
        lax.setKodIata("LAX");
        lax.setKodIcao("KLAX");
        lax.setNazwa("Los Angeles Intl");
        lax.setMiasto("Los Angeles");
        lax.setStrefaCzasowa("UTC-8");
        lax.setCzyBaza("N");
        lax.setIdKraju(1);
        lax = lotniskoRepository.save(lax);

        Trasa wawLax = new Trasa();
        wawLax.setLotniskoOdlotu(lotniskoRepository.findById(1).orElseThrow());
        wawLax.setLotniskoPrzylotu(lax);
        wawLax.setKodTrasy("WAW-LAX");
        wawLax.setDystansKm(9650);
        wawLax.setStandardowyCzasLotu(720);
        wawLax.setCzyAktywna("T");
        wawLax = trasaRepository.save(wawLax);

        // 1. Add flight exceeding range (Embraer 195 id=3 max 4260 km, Boeing 737 id=1 max 6570 km)
        RedirectAttributesModelMap rangeRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO021", wawLax.getId(), 3, "2026-12-10T10:00", null, "G10",
                null, true, false, null, 4, false, 60, null, rangeRa);
        assertTrue(rangeRa.getFlashAttributes().containsKey("error"));
        assertTrue(rangeRa.getFlashAttributes().get("error").toString().contains("BLOKADA OPERACYJNA"));

        // 2. Add flight with aircraft in maintenance (SP-LVB id=2, status S)
        RedirectAttributesModelMap maintRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO382", 2, 2, "2026-12-10T10:00", null, "G10",
                null, true, false, null, 4, false, 60, null, maintRa);
        assertTrue(maintRa.getFlashAttributes().containsKey("error"));
        assertTrue(maintRa.getFlashAttributes().get("error").toString().contains("BLOKADA OPERACYJNA"));

        // 3. Edit existing flight (LO381 id=2, WAW-FRA 890 km) to use SP-LVB in maintenance -> blocked
        RedirectAttributesModelMap editMaintRa = new RedirectAttributesModelMap();
        adminController.edytujLot(2, 2, "P", "G04", null, editMaintRa);
        assertTrue(editMaintRa.getFlashAttributes().containsKey("error"));
        assertEquals(3, lotRepository.findById(2).orElseThrow().getSamolot().getId());

        // 4. Edit a long-haul flight (assign WAW-LAX to LO381 in test) to short-range SP-LNA (4260 km) -> blocked
        Lot lo381 = lotRepository.findById(2).orElseThrow();
        lo381.setTrasa(wawLax);
        lotRepository.save(lo381);
        RedirectAttributesModelMap editRangeRa = new RedirectAttributesModelMap();
        adminController.edytujLot(2, 1, "P", "G04", null, editRangeRa);
        assertTrue(editRangeRa.getFlashAttributes().containsKey("error"));
        assertTrue(editRangeRa.getFlashAttributes().get("error").toString().contains("BLOKADA OPERACYJNA"));
    }

    @Test
    void aircraftConcurrentFlightConflictValidation() {
        // LO381 (id=2) uses samolot id=3 on 2026-11-22 12:00-13:55
        // Overlapping slot -> blocked
        RedirectAttributesModelMap overlapRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO901", 2, 3, "2026-11-22T13:00", "2026-11-22T14:55", "G05",
                null, false, false, null, 4, false, 60, null, overlapRa);
        assertTrue(overlapRa.getFlashAttributes().containsKey("error"));
        assertTrue(overlapRa.getFlashAttributes().get("error").toString().contains("KONFLIKT SAMOLOTU"));

        // Within 30-min turnaround buffer (14:10 < 13:55 + 30 min) -> blocked
        RedirectAttributesModelMap bufferRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO902", 2, 3, "2026-11-22T14:10", "2026-11-22T16:00", "G05",
                null, false, false, null, 4, false, 60, null, bufferRa);
        assertTrue(bufferRa.getFlashAttributes().containsKey("error"));
        assertTrue(bufferRa.getFlashAttributes().get("error").toString().contains("KONFLIKT SAMOLOTU"));

        // >= 30 min after arrival (14:30) -> allowed
        RedirectAttributesModelMap okRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO903", 2, 3, "2026-11-22T14:30", "2026-11-22T16:25", "G05",
                null, false, false, null, 4, false, 60, null, okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));

        // Editing LO285 (id=3, 2026-11-22 16:40-19:20, samolot 1) to use samolot 3 while LO903 is 14:30-16:25 (15 min gap < 30 min) -> blocked
        RedirectAttributesModelMap editConflictRa = new RedirectAttributesModelMap();
        adminController.edytujLot(3, 3, "P", "G09", null, editConflictRa);
        assertTrue(editConflictRa.getFlashAttributes().containsKey("error"));
        assertTrue(editConflictRa.getFlashAttributes().get("error").toString().contains("KONFLIKT SAMOLOTU"));
    }

    @Test
    void returnFlightAutoGenerationCreatesReverseRouteAndReturnLeg() {
        // Turnaround < 30 min -> rejected and no orphaned FRA-WAW route created
        RedirectAttributesModelMap badBreakRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO500", 2, 1, "2026-12-15T10:00", null, "G07",
                null, true, false, null, 4, true, 15, null, badBreakRa);
        assertTrue(badBreakRa.getFlashAttributes().containsKey("error"));
        assertTrue(trasaRepository.findByLotniskoOdlotuIdAndLotniskoPrzylotuId(4, 1).isEmpty());

        // Valid single flight with return (WAW-FRA id=2 -> auto-creates FRA-WAW, LO500 + LO501)
        RedirectAttributesModelMap okRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO500", 2, 1, "2026-12-15T10:00", null, "G07",
                null, true, false, null, 4, true, 60, null, okRa);
        assertTrue(okRa.getFlashAttributes().containsKey("success"));
        assertTrue(trasaRepository.findByLotniskoOdlotuIdAndLotniskoPrzylotuId(4, 1).isPresent());

        Lot outbound = lotRepository.findAll().stream()
                .filter(l -> "LO500".equals(l.getNumerLotu()))
                .findFirst().orElseThrow();
        Lot inbound = lotRepository.findAll().stream()
                .filter(l -> "LO501".equals(l.getNumerLotu()))
                .findFirst().orElseThrow();

        assertEquals(outbound.getSamolot().getId(), inbound.getSamolot().getId());
        assertEquals("FRA-WAW", inbound.getTrasa().getKodTrasy());
        assertEquals(outbound.getPlanowanyPrzylot().plusMinutes(60), inbound.getPlanowanyOdlot());

        // Cyclic (2 Mondays over 2 weeks) + return flight -> 4 flights created
        long beforeCyclic = lotRepository.count();
        RedirectAttributesModelMap cyclicRetRa = new RedirectAttributesModelMap();
        adminController.dodajLot(
                "LO600", 2, 1, "2026-12-21T08:00", null, "G08",
                null, true, true, List.of(1), 2, true, 60, "LO609", cyclicRetRa);
        assertTrue(cyclicRetRa.getFlashAttributes().containsKey("success"));
        assertEquals(beforeCyclic + 4, lotRepository.count());
    }

    @Test
    void financialPanelComputesRevenueExpensesAndBalance() {
        ConcurrentModel model = new ConcurrentModel();
        String view = adminController.finanse(model);
        assertEquals("admin/finanse", view);

        // Seeded tickets: 650 + 1850 + 520 + 1920 = 4940.00
        assertEquals(0, new BigDecimal("4940.00").compareTo((BigDecimal) model.getAttribute("przychodyBilety")));
        // Seeded maintenance: 18500 + 95000 + 24000 = 137500.00
        assertEquals(0, new BigDecimal("137500.00").compareTo((BigDecimal) model.getAttribute("kosztyPrzegladow")));
        // Seeded active salaries: 28000 + 18500 + 8500 + 14000 = 69000.00
        assertEquals(0, new BigDecimal("69000.00").compareTo((BigDecimal) model.getAttribute("kosztyWynagrodzen")));
        // Total expenses: 206500.00; balance: -201560.00
        assertEquals(0, new BigDecimal("206500.00").compareTo((BigDecimal) model.getAttribute("wydatkiLacznie")));
        assertEquals(0, new BigDecimal("-201560.00").compareTo((BigDecimal) model.getAttribute("bilans")));
    }

    @Test
    void routeDistanceAndDurationAutoCalculationWithManualFallback() {
        int wawLhr = airlineLogicService.obliczDystansKm("WAW", "LHR").orElseThrow();
        assertTrue(wawLhr >= 1400 && wawLhr <= 1500, "Unexpected WAW-LHR distance: " + wawLhr);

        int wawLax = airlineLogicService.obliczDystansKm("WAW", "LAX").orElseThrow();
        assertTrue(wawLax >= 9500 && wawLax <= 9800, "Unexpected WAW-LAX distance: " + wawLax);

        assertTrue(airlineLogicService.obliczDystansKm("WAW", "ZZZ").isEmpty());

        var est = adminController.szacujTrase(1, 3);
        assertEquals(Boolean.TRUE, est.get("auto"));
        assertNotNull(est.get("dystansKm"));

        // FRA (4) -> LHR (3), both known -> auto distance & duration
        RedirectAttributesModelMap autoRa = new RedirectAttributesModelMap();
        adminController.dodajTrase(4, 3, null, autoRa);
        assertTrue(autoRa.getFlashAttributes().containsKey("success"));
        Trasa fraLhr = trasaRepository.findByLotniskoOdlotuIdAndLotniskoPrzylotuId(4, 3).orElseThrow();
        assertTrue(fraLhr.getDystansKm() > 500 && fraLhr.getStandardowyCzasLotu() > 40);

        // Unknown airport ZZZ -> null distance rejected, manual distance auto-calculates duration
        Lotnisko zzz = new Lotnisko();
        zzz.setKodIata("ZZZ");
        zzz.setKodIcao("ZZZZ");
        zzz.setNazwa("Test Unknown");
        zzz.setMiasto("Testowo");
        zzz.setStrefaCzasowa("UTC+1");
        zzz.setCzyBaza("N");
        zzz.setIdKraju(1);
        zzz = lotniskoRepository.save(zzz);

        RedirectAttributesModelMap missingDistRa = new RedirectAttributesModelMap();
        adminController.dodajTrase(1, zzz.getId(), null, missingDistRa);
        assertTrue(missingDistRa.getFlashAttributes().containsKey("error"));
        assertTrue(trasaRepository.findByLotniskoOdlotuIdAndLotniskoPrzylotuId(1, zzz.getId()).isEmpty());

        RedirectAttributesModelMap manualDistRa = new RedirectAttributesModelMap();
        adminController.dodajTrase(1, zzz.getId(), 1000, manualDistRa);
        assertTrue(manualDistRa.getFlashAttributes().containsKey("success"));
        Trasa wawZzz = trasaRepository.findByLotniskoOdlotuIdAndLotniskoPrzylotuId(1, zzz.getId()).orElseThrow();
        assertEquals(1000, wawZzz.getDystansKm());
        assertEquals(98, wawZzz.getStandardowyCzasLotu());
    }

    @Test
    void statusLotuAlignmentCrewAndPassengerAndConflicts() {
        // Crew can set status T (in flight)
        UsernamePasswordAuthenticationToken crewAuth = new UsernamePasswordAuthenticationToken(
                "80051212345", "N/A", List.of(new SimpleGrantedAuthority("ROLE_CREW")));
        RedirectAttributesModelMap crewRa = new RedirectAttributesModelMap();
        crewController.aktualizujStatusLotu(2, "T", "G04", crewAuth, crewRa);
        assertTrue(crewRa.getFlashAttributes().containsKey("success"));
        assertEquals("T", lotRepository.findById(2).orElseThrow().getStatusLotu());

        // Passenger cannot edit or cancel in-flight (T) ticket
        UsernamePasswordAuthenticationToken janAuth = new UsernamePasswordAuthenticationToken(
                "jan.kowalski@example.com", "N/A", List.of(new SimpleGrantedAuthority("ROLE_PAX")));
        Lot lo381 = lotRepository.findById(2).orElseThrow();
        lo381.setStatusLotu("P");
        lotRepository.save(lo381);
        homeController.kupBilet(lo381.getId(), 1, "10B", null, null, null, null, null, null, janAuth, new RedirectAttributesModelMap(), new ConcurrentModel());
        Bilet ticket = biletRepository.findByLotId(lo381.getId()).stream()
                .filter(b -> "10B".equals(b.getNrMiejsca())).findFirst().orElseThrow();

        // Delayed (S) ticket CAN be edited by passenger
        lo381.setStatusLotu("S");
        lotRepository.save(lo381);
        RedirectAttributesModelMap editDelayedRa = new RedirectAttributesModelMap();
        homeController.zapiszEdycjeBiletu(ticket.getId(), 1, "11B", janAuth, editDelayedRa, new ConcurrentModel());
        assertTrue(editDelayedRa.getFlashAttributes().containsKey("success"));
        assertEquals("11B", biletRepository.findById(ticket.getId()).orElseThrow().getNrMiejsca());

        // In-flight (T) ticket CANNOT be edited or cancelled
        lo381.setStatusLotu("T");
        lotRepository.save(lo381);
        RedirectAttributesModelMap editInFlightRa = new RedirectAttributesModelMap();
        homeController.zapiszEdycjeBiletu(ticket.getId(), 1, "12B", janAuth, editInFlightRa, new ConcurrentModel());
        assertTrue(editInFlightRa.getFlashAttributes().containsKey("error"));
        RedirectAttributesModelMap cancelInFlightRa = new RedirectAttributesModelMap();
        homeController.anulujBiletPasazera(ticket.getId(), janAuth, cancelInFlightRa);
        assertTrue(cancelInFlightRa.getFlashAttributes().containsKey("error"));

        // Cancelled (O) flight does not cause aircraft or crew conflict
        lo381.setStatusLotu("O");
        lotRepository.save(lo381);
        List<Lot> allFlights = lotRepository.findAllWithZaloga();
        assertTrue(airlineLogicService.znajdzKonfliktSamolotu(
                lo381.getSamolot().getId(),
                LocalDateTime.of(2026, 11, 22, 13, 0),
                LocalDateTime.of(2026, 11, 22, 15, 0),
                lo381.getTrasa(), null, allFlights).isEmpty());
        Pracownik kapitan = pracownikRepository.findById(1).orElseThrow();
        assertTrue(airlineLogicService.sprawdzKonfliktyZalogi(
                List.of(kapitan),
                LocalDateTime.of(2026, 11, 22, 13, 0),
                LocalDateTime.of(2026, 11, 22, 15, 0),
                lo381.getTrasa(), null, allFlights).isEmpty());
    }

    @Test
    void salesBlockedForLandedAndCancelledFlights() {
        // Seeded LO281 (id=1) has status L
        List<Lot> searchResults = lotRepository.szukajLotow(1, 3, null, null);
        assertTrue(searchResults.stream().noneMatch(l -> l.getId().equals(1)));

        RedirectAttributesModelMap getRa = new RedirectAttributesModelMap();
        assertEquals("redirect:/", homeController.formularzRezerwacji(1, null, getRa, new ConcurrentModel()));
        assertTrue(getRa.getFlashAttributes().containsKey("error"));

        RedirectAttributesModelMap postRa = new RedirectAttributesModelMap();
        assertEquals("redirect:/", homeController.kupBilet(1, 1, "15A", "Jan", "Gosc", "gosc@test.pl",
                "XX123456", "1990-01-01", null, null, postRa, new ConcurrentModel()));
        assertTrue(postRa.getFlashAttributes().containsKey("error"));

        // Cancel LO381 (id=2) -> excluded from layover search KRK->FRA and direct search
        Lot lo381 = lotRepository.findById(2).orElseThrow();
        lo381.setStatusLotu("O");
        lotRepository.save(lo381);
        assertTrue(lotRepository.szukajLotow(1, 4, null, null).stream().noneMatch(l -> l.getId().equals(2)));
        assertTrue(airlineLogicService.szukajPolaczenZPrzesiadka(2, 4, LocalDate.of(2026, 11, 22), lotRepository.findAll()).isEmpty());
    }

    @Test
    void deleteAssignedEmployeePreservesEmploymentHistory() {
        int zatrudnieniaBefore = zatrudnienieRepository.findByIdPracownika(1).size();
        assertTrue(zatrudnieniaBefore > 0);

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        adminController.usunPracownika(1, ra);
        assertTrue(ra.getFlashAttributes().containsKey("error"));
        assertTrue(pracownikRepository.findById(1).isPresent());
        assertEquals(zatrudnieniaBefore, zatrudnienieRepository.findByIdPracownika(1).size());
    }

    @Test
    void cabinSeatMapExactCountsZeroBusinessAndWidebodyLayout() {
        // Seeded Embraer 195 (id=2): 12 Business, 106 Economy (2-2 layout)
        TypSamolotu e195 = typSamolotuRepository.findById(2).orElseThrow();
        List<RzadMiejsc> e195Cabin = airlineLogicService.zbudujMapeKabiny(e195);
        long bizCount = e195Cabin.stream().filter(r -> r.klasaId() == 2)
                .mapToLong(r -> r.lewaStrona().size() + r.prawaStrona().size()).sum();
        long ecoCount = e195Cabin.stream().filter(r -> r.klasaId() == 1)
                .mapToLong(r -> r.lewaStrona().size() + r.prawaStrona().size()).sum();
        assertEquals(12, bizCount);
        assertEquals(106, ecoCount);
        assertEquals(2, e195Cabin.get(0).lewaStrona().size());

        // Type with 0 Business (Economy only: 120) -> 0 Business seats
        TypSamolotu allEco = new TypSamolotu();
        allEco.setProducent("Test");
        allEco.setModel("Eco120");
        allEco.setPredkoscPrzelotowa(800);
        allEco.setZasiegKm(3000);
        allEco.setWymaganaZaloga(4);
        allEco = typSamolotuRepository.save(allEco);
        KonfiguracjaMiejsc kmEco = new KonfiguracjaMiejsc();
        kmEco.setIdTypu(allEco.getId());
        kmEco.setIdKlasy(1);
        kmEco.setLiczbaMiejsc(120);
        konfiguracjaMiejscRepository.save(kmEco);
        List<RzadMiejsc> allEcoCabin = airlineLogicService.zbudujMapeKabiny(allEco);
        assertEquals(0, allEcoCabin.stream().filter(r -> r.klasaId() == 2).count());

        // Widebody >= 130 seats (A330: 24 Business + 256 Economy) -> 3-3 layout
        TypSamolotu a330 = new TypSamolotu();
        a330.setProducent("Airbus");
        a330.setModel("A330-300");
        a330.setPredkoscPrzelotowa(871);
        a330.setZasiegKm(11750);
        a330.setWymaganaZaloga(10);
        a330 = typSamolotuRepository.save(a330);
        KonfiguracjaMiejsc a330Eco = new KonfiguracjaMiejsc();
        a330Eco.setIdTypu(a330.getId());
        a330Eco.setIdKlasy(1);
        a330Eco.setLiczbaMiejsc(256);
        konfiguracjaMiejscRepository.save(a330Eco);
        KonfiguracjaMiejsc a330Biz = new KonfiguracjaMiejsc();
        a330Biz.setIdTypu(a330.getId());
        a330Biz.setIdKlasy(2);
        a330Biz.setLiczbaMiejsc(24);
        konfiguracjaMiejscRepository.save(a330Biz);
        List<RzadMiejsc> a330Cabin = airlineLogicService.zbudujMapeKabiny(a330);
        assertEquals(3, a330Cabin.get(0).lewaStrona().size());
        assertEquals(3, a330Cabin.get(0).prawaStrona().size());
        assertEquals(280, a330Cabin.stream().mapToLong(r -> r.lewaStrona().size() + r.prawaStrona().size()).sum());
    }

    @Test
    void janKowalskiPasswordChangeIsRespectedByAuthService() {
        UsernamePasswordAuthenticationToken janAuth = new UsernamePasswordAuthenticationToken(
                "jan.kowalski@example.com", "N/A", List.of(new SimpleGrantedAuthority("ROLE_PAX")));
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        homeController.edytujProfilPasazera(
                "Jan", "Kowalski", "EA1234567", "1990-04-12", "+48501234567",
                "Marszalkowska", "10", "4", "Warszawa", null, 1, "nowehaslo99", janAuth, ra);
        assertTrue(ra.getFlashAttributes().containsKey("success"));

        UserDetails details = userDetailsService.loadUserByUsername("jan.kowalski@example.com");
        assertTrue(passwordEncoder.matches("nowehaslo99", details.getPassword()));
        assertFalse(passwordEncoder.matches("pasazer123", details.getPassword()));
    }

    @Test
    void guestBookingRejectsRegisteredEmailAndAdminEditValidatesPriceAndSeat() {
        // Guest trying to book under registered email (jan.kowalski@example.com)
        ConcurrentModel guestModel = new ConcurrentModel();
        String guestView = homeController.kupBilet(
                2, 1, "10C", "Jan", "Kowalski", "jan.kowalski@example.com",
                "ZZ123456", "1990-04-12", null, null, new RedirectAttributesModelMap(), guestModel);
        assertEquals("rezerwacja", guestView);
        assertNotNull(guestModel.getAttribute("error"));

        // Admin edit rejects non-positive price
        RedirectAttributesModelMap badPriceRa = new RedirectAttributesModelMap();
        adminController.edytujBiletPrzezAdmina(3, 2, 1, "14F", new BigDecimal("0.00"), badPriceRa);
        assertTrue(badPriceRa.getFlashAttributes().containsKey("error"));

        // Admin edit rejects seat/class mismatch (01A is Business on E195, passing Economy id=1)
        RedirectAttributesModelMap badSeatRa = new RedirectAttributesModelMap();
        adminController.edytujBiletPrzezAdmina(3, 2, 1, "01A", new BigDecimal("500.00"), badSeatRa);
        assertTrue(badSeatRa.getFlashAttributes().containsKey("error"));
    }

    @Test
    void ruleR5BlocksStartWithoutCompleteCrewAndAllowsFullCrew() {
        // Seeded lot 3 (LO285) has no crew -> Admin cannot start (T)
        RedirectAttributesModelMap adminRa = new RedirectAttributesModelMap();
        adminController.edytujLot(3, 1, "T", "G09", null, adminRa);
        assertTrue(adminRa.getFlashAttributes().containsKey("error"));
        assertTrue(adminRa.getFlashAttributes().get("error").toString().contains("R5"));
        assertEquals("S", lotRepository.findById(3).orElseThrow().getStatusLotu());

        // Crew cannot start lot 2 if steward is missing
        Lot lo381 = lotRepository.findById(2).orElseThrow();
        lo381.getZaloga().removeIf(p -> p.getId().equals(3));
        lotRepository.save(lo381);
        UsernamePasswordAuthenticationToken crewAuth = new UsernamePasswordAuthenticationToken(
                "80051212345", "N/A", List.of(new SimpleGrantedAuthority("ROLE_CREW")));
        RedirectAttributesModelMap crewBlockRa = new RedirectAttributesModelMap();
        crewController.aktualizujStatusLotu(2, "T", "G04", crewAuth, crewBlockRa);
        assertTrue(crewBlockRa.getFlashAttributes().containsKey("error"));
        assertTrue(crewBlockRa.getFlashAttributes().get("error").toString().contains("R5"));

        // Restore full crew -> start (T) succeeds and sets rzeczywistyOdlot
        lo381.getZaloga().add(pracownikRepository.findById(3).orElseThrow());
        lotRepository.save(lo381);
        RedirectAttributesModelMap crewOkRa = new RedirectAttributesModelMap();
        crewController.aktualizujStatusLotu(2, "T", "G04", crewAuth, crewOkRa);
        assertTrue(crewOkRa.getFlashAttributes().containsKey("success"));
        Lot started = lotRepository.findById(2).orElseThrow();
        assertEquals("T", started.getStatusLotu());
        assertNotNull(started.getRzeczywistyOdlot());
    }

    @Test
    void transactionT10UpdatesFlightTimesAndHoursWithoutDoubleCounting() {
        Lot lo381 = lotRepository.findById(2).orElseThrow();
        double hoursBefore = lo381.getSamolot().getWylataneGodziny();

        UsernamePasswordAuthenticationToken crewAuth = new UsernamePasswordAuthenticationToken(
                "80051212345", "N/A", List.of(new SimpleGrantedAuthority("ROLE_CREW")));
        RedirectAttributesModelMap landRa = new RedirectAttributesModelMap();
        crewController.aktualizujStatusLotu(2, "L", "G04", crewAuth, landRa);
        assertTrue(landRa.getFlashAttributes().containsKey("success"));

        Lot landed = lotRepository.findById(2).orElseThrow();
        assertEquals("L", landed.getStatusLotu());
        assertNotNull(landed.getRzeczywistyOdlot());
        assertNotNull(landed.getRzeczywistyPrzylot());
        assertTrue(landed.getRzeczywistyPrzylot().isAfter(landed.getRzeczywistyOdlot()));
        double hoursAfterFirstLand = samolotRepository.findById(landed.getSamolot().getId()).orElseThrow().getWylataneGodziny();
        assertTrue(hoursAfterFirstLand > hoursBefore);

        // Re-saving as L must not double-count hours
        RedirectAttributesModelMap repeatRa = new RedirectAttributesModelMap();
        adminController.edytujLot(2, landed.getSamolot().getId(), "L", "G04", null, repeatRa);
        assertTrue(repeatRa.getFlashAttributes().containsKey("success"));
        double hoursAfterRepeat = samolotRepository.findById(landed.getSamolot().getId()).orElseThrow().getWylataneGodziny();
        assertEquals(hoursAfterFirstLand, hoursAfterRepeat, 0.001);
    }

    @Test
    void krajeAndPocztyAreSavedAndReusedAcrossForms() {
        RedirectAttributesModelMap airportRa = new RedirectAttributesModelMap();
        adminController.dodajLotnisko("MUC", "EDDM", "Munich Airport", "Monachium", "UTC+1", "N", 3, airportRa);
        assertTrue(airportRa.getFlashAttributes().containsKey("success"));
        Lotnisko muc = lotniskoRepository.findAll().stream()
                .filter(l -> "MUC".equals(l.getKodIata())).findFirst().orElseThrow();
        assertEquals(3, muc.getIdKraju());

        long pocztyBefore = pocztaRepository.count();
        RedirectAttributesModelMap staffRa = new RedirectAttributesModelMap();
        adminController.dodajPracownika(
                "Stefan", "Nowak", null, "1990-03-10", "CC-DE-9988",
                3, "Gdansk", "Dluga", "1", "80-001", 3, staffRa);
        assertTrue(staffRa.getFlashAttributes().containsKey("success"));
        assertEquals(pocztyBefore + 1, pocztaRepository.count());

        Pracownik stefan = pracownikRepository.findByNrLicencjiLotniczejIgnoreCase("CC-DE-9988").orElseThrow();
        assertEquals(3, stefan.getAdres().getIdKraju());
        Integer createdPocztaId = stefan.getAdres().getIdPoczty();

        // Passenger edit using the same postal code (case-insensitive) reuses the same Poczta row
        UsernamePasswordAuthenticationToken janAuth = new UsernamePasswordAuthenticationToken(
                "jan.kowalski@example.com", "N/A", List.of(new SimpleGrantedAuthority("ROLE_PAX")));
        RedirectAttributesModelMap paxRa = new RedirectAttributesModelMap();
        homeController.edytujProfilPasazera(
                "Jan", "Kowalski", "EA1234567", "1990-04-12", "+48501234567",
                "Dluga", "2", null, "Gdansk", "80-001", 3, null, janAuth, paxRa);
        assertTrue(paxRa.getFlashAttributes().containsKey("success"));
        assertEquals(pocztyBefore + 1, pocztaRepository.count());
        Pasazer jan = pasazerRepository.findByEmail("jan.kowalski@example.com").orElseThrow();
        assertEquals(createdPocztaId, jan.getAdres().getIdPoczty());
        assertEquals(3, jan.getAdres().getIdKraju());
    }

    @Test
    void salaryEditAndPositionPromotionMaintainHistory() {
        // Salary edit rejects <= 0 and saves valid value
        RedirectAttributesModelMap badSalaryRa = new RedirectAttributesModelMap();
        adminController.edytujWynagrodzenieStanowiska(3, new BigDecimal("0.00"), badSalaryRa);
        assertTrue(badSalaryRa.getFlashAttributes().containsKey("error"));

        RedirectAttributesModelMap okSalaryRa = new RedirectAttributesModelMap();
        adminController.edytujWynagrodzenieStanowiska(3, new BigDecimal("9500.00"), okSalaryRa);
        assertTrue(okSalaryRa.getFlashAttributes().containsKey("success"));
        Stanowisko steward = stanowiskoRepository.findById(3).orElseThrow();
        assertEquals(0, new BigDecimal("9500.00").compareTo(steward.getWynagrodzenie()));

        // Promoting First Officer (id=2, CPL-PL-2045) to Kapitan (id=1) requires ATPL
        RedirectAttributesModelMap noAtplRa = new RedirectAttributesModelMap();
        adminController.zmienStanowiskoPracownika(2, 1, null, noAtplRa);
        assertTrue(noAtplRa.getFlashAttributes().containsKey("error"));

        RedirectAttributesModelMap okPromoteRa = new RedirectAttributesModelMap();
        adminController.zmienStanowiskoPracownika(2, 1, "ATPL-PL-2045", okPromoteRa);
        assertTrue(okPromoteRa.getFlashAttributes().containsKey("success"));

        List<Zatrudnienie> historia = zatrudnienieRepository.findByIdPracownika(2);
        assertEquals(2, historia.size());
        assertTrue(historia.stream().anyMatch(z -> z.getIdStanowiska().equals(2) && z.getDataDo() != null));
        assertTrue(historia.stream().anyMatch(z -> z.getIdStanowiska().equals(1) && z.getDataDo() == null));
        assertEquals("ATPL-PL-2045", pracownikRepository.findById(2).orElseThrow().getNrLicencjiLotniczej());
    }

    @Test
    void flightManifestT7AndDeskPassengerRegistration() {
        ConcurrentModel manifestModel = new ConcurrentModel();
        assertEquals("admin/manifest", adminController.manifestLotu(1, manifestModel));
        @SuppressWarnings("unchecked")
        List<Bilet> bilety = (List<Bilet>) manifestModel.getAttribute("bilety");
        Lot lot = (Lot) manifestModel.getAttribute("lot");
        assertEquals(2, bilety.size());
        assertEquals(3, lot.getZaloga().size());
        assertEquals(0, new BigDecimal("2500.00").compareTo((BigDecimal) manifestModel.getAttribute("sumaPrzychodow")));
        assertEquals(186, manifestModel.getAttribute("pojemnosc"));

        RedirectAttributesModelMap addPaxRa = new RedirectAttributesModelMap();
        adminController.dodajPasazera(
                "Maja", "Krol", "maja.krol@test.pl", "CD1122334", "1994-07-07", "+48500111222",
                "Dluga", "9", "Gdansk", "80-831", 1, addPaxRa);
        assertTrue(addPaxRa.getFlashAttributes().containsKey("success"));
        Pasazer maja = pasazerRepository.findByEmail("maja.krol@test.pl").orElseThrow();
        assertEquals(1, maja.getAdres().getIdKraju());
        assertNotNull(maja.getAdres().getIdPoczty());

        RedirectAttributesModelMap dupEmailRa = new RedirectAttributesModelMap();
        adminController.dodajPasazera(
                "Maja2", "Krol", "maja.krol@test.pl", "CD9999999", "1994-07-07", null,
                "Dluga", "9", "Gdansk", "80-831", 1, dupEmailRa);
        assertTrue(dupEmailRa.getFlashAttributes().containsKey("error"));
    }

    @Test
    void staffAndFinanceRolesAuthenticateAndRouteToPanel() {
        UserDetails staff = userDetailsService.loadUserByUsername("staff");
        UserDetails obsluga = userDetailsService.loadUserByUsername("obsluga");
        assertTrue(staff.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF")));
        assertTrue(obsluga.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF")));
        assertTrue(passwordEncoder.matches("staff123", staff.getPassword()));

        UserDetails finanse = userDetailsService.loadUserByUsername("finanse");
        UserDetails finance = userDetailsService.loadUserByUsername("finance");
        assertTrue(finanse.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_FINANCE")));
        assertTrue(finance.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_FINANCE")));
        assertTrue(passwordEncoder.matches("finanse123", finanse.getPassword()));

        UsernamePasswordAuthenticationToken staffAuth = new UsernamePasswordAuthenticationToken(
                "staff", "N/A", staff.getAuthorities());
        UsernamePasswordAuthenticationToken financeAuth = new UsernamePasswordAuthenticationToken(
                "finanse", "N/A", finanse.getAuthorities());
        assertEquals("redirect:/admin/panel", homeController.dashboard(staffAuth));
        assertEquals("redirect:/admin/panel", homeController.dashboard(financeAuth));
    }
}
