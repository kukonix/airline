package pl.pw.bada.airline.service;

import org.springframework.stereotype.Service;
import pl.pw.bada.airline.model.*;
import pl.pw.bada.airline.repository.CennikRepository;
import pl.pw.bada.airline.repository.KonfiguracjaMiejscRepository;
import pl.pw.bada.airline.repository.KrajRepository;
import pl.pw.bada.airline.repository.PocztaRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class AirlineLogicService {

    private static final int BUFOR_OPERACYJNY_MIN = 30;
    private static final int MIN_PRZESIADKA_MIN = 45;
    private static final int MAX_PRZESIADKA_MIN = 24 * 60;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // shortcut: static coordinates for ~50 common IATA airports, replace with DB lat/lon columns or OurAirports CSV if full global coverage is needed
    private static final Map<String, double[]> WSPOLRZEDNE_LOTNISK = Map.ofEntries(
            Map.entry("WAW", new double[]{52.1657, 20.9671}),
            Map.entry("WMI", new double[]{52.4511, 20.6518}),
            Map.entry("KRK", new double[]{50.0777, 19.7848}),
            Map.entry("GDN", new double[]{54.3776, 18.4662}),
            Map.entry("KTW", new double[]{50.4743, 19.0800}),
            Map.entry("WRO", new double[]{51.1027, 16.8858}),
            Map.entry("POZ", new double[]{52.4210, 16.8263}),
            Map.entry("RZE", new double[]{50.1100, 22.0190}),
            Map.entry("SZZ", new double[]{53.5847, 14.9022}),
            Map.entry("BZG", new double[]{53.0968, 17.9777}),
            Map.entry("LUZ", new double[]{51.2403, 22.7136}),
            Map.entry("LHR", new double[]{51.4700, -0.4543}),
            Map.entry("LGW", new double[]{51.1537, -0.1821}),
            Map.entry("STN", new double[]{51.8850, 0.2350}),
            Map.entry("FRA", new double[]{50.0379, 8.5622}),
            Map.entry("MUC", new double[]{48.3537, 11.7750}),
            Map.entry("BER", new double[]{52.3667, 13.5033}),
            Map.entry("CDG", new double[]{49.0097, 2.5479}),
            Map.entry("ORY", new double[]{48.7262, 2.3652}),
            Map.entry("AMS", new double[]{52.3105, 4.7683}),
            Map.entry("MAD", new double[]{40.4983, -3.5676}),
            Map.entry("BCN", new double[]{41.2974, 2.0833}),
            Map.entry("FCO", new double[]{41.8003, 12.2389}),
            Map.entry("MXP", new double[]{45.6301, 8.7231}),
            Map.entry("VIE", new double[]{48.1103, 16.5697}),
            Map.entry("PRG", new double[]{50.1008, 14.2600}),
            Map.entry("ZRH", new double[]{47.4582, 8.5555}),
            Map.entry("CPH", new double[]{55.6180, 12.6508}),
            Map.entry("ARN", new double[]{59.6498, 17.9238}),
            Map.entry("OSL", new double[]{60.1976, 11.1004}),
            Map.entry("HEL", new double[]{60.3172, 24.9633}),
            Map.entry("DUB", new double[]{53.4264, -6.2499}),
            Map.entry("LIS", new double[]{38.7756, -9.1354}),
            Map.entry("ATH", new double[]{37.9364, 23.9445}),
            Map.entry("IST", new double[]{41.2753, 28.7519}),
            Map.entry("DXB", new double[]{25.2532, 55.3657}),
            Map.entry("DOH", new double[]{25.2731, 51.6081}),
            Map.entry("JFK", new double[]{40.6413, -73.7781}),
            Map.entry("EWR", new double[]{40.6895, -74.1745}),
            Map.entry("ORD", new double[]{41.9742, -87.9073}),
            Map.entry("LAX", new double[]{33.9416, -118.4085}),
            Map.entry("SFO", new double[]{37.6213, -122.3790}),
            Map.entry("MIA", new double[]{25.7959, -80.2870}),
            Map.entry("YYZ", new double[]{43.6777, -79.6248}),
            Map.entry("NRT", new double[]{35.7720, 140.3929}),
            Map.entry("HND", new double[]{35.5494, 139.7798}),
            Map.entry("ICN", new double[]{37.4602, 126.4407}),
            Map.entry("SIN", new double[]{1.3644, 103.9915}),
            Map.entry("BKK", new double[]{13.6900, 100.7501}),
            Map.entry("SYD", new double[]{-33.9399, 151.1753})
    );

    public record RzadMiejsc(int numerRzedu, String klasaNazwa, Integer klasaId, List<String> lewaStrona, List<String> prawaStrona) {}

    public record PolaczenieZPrzesiadka(Lot lot1,
                                        Lot lot2,
                                        Lotnisko lotniskoPrzesiadki,
                                        long czasPrzesiadkiMin,
                                        long lacznyCzasPodrozyMin,
                                        int lacznyDystansKm,
                                        double cenaOd) {}

    private final KonfiguracjaMiejscRepository konfiguracjaMiejscRepository;
    private final PocztaRepository pocztaRepository;
    private final KrajRepository krajRepository;
    private final CennikRepository cennikRepository;

    public AirlineLogicService(KonfiguracjaMiejscRepository konfiguracjaMiejscRepository,
                               PocztaRepository pocztaRepository,
                               KrajRepository krajRepository,
                               CennikRepository cennikRepository) {
        this.konfiguracjaMiejscRepository = konfiguracjaMiejscRepository;
        this.pocztaRepository = pocztaRepository;
        this.krajRepository = krajRepository;
        this.cennikRepository = cennikRepository;
    }

    public Cennik pobierzCennik() {
        return cennikRepository.findById(1).orElseGet(() -> new Cennik(1, 350.0, 0.30, 2.2));
    }

    public Cennik zapiszCennik(double stawkaBazowa, double stawkaZaKm, double mnoznikBusiness) {
        return cennikRepository.save(new Cennik(1, stawkaBazowa, stawkaZaKm, mnoznikBusiness));
    }

    public List<RzadMiejsc> zbudujMapeKabiny(TypSamolotu typ) {
        List<KonfiguracjaMiejsc> konfigi = konfiguracjaMiejscRepository.findByIdTypu(typ.getId());
        int miejscaBusiness = konfigi.stream()
                .filter(k -> k.getIdKlasy() == 2)
                .mapToInt(KonfiguracjaMiejsc::getLiczbaMiejsc)
                .findFirst()
                .orElse(konfigi.isEmpty() ? 12 : 0);
        int miejscaEconomy = konfigi.stream()
                .filter(k -> k.getIdKlasy() == 1)
                .mapToInt(KonfiguracjaMiejsc::getLiczbaMiejsc)
                .findFirst()
                .orElse(konfigi.isEmpty() ? 100 : 0);

        boolean uklad3x3 = (miejscaBusiness + miejscaEconomy) >= 130;
        List<String> lewaKolumny = uklad3x3 ? List.of("A", "B", "C") : List.of("A", "B");
        List<String> prawaKolumny = uklad3x3 ? List.of("D", "E", "F") : List.of("C", "D");

        List<RzadMiejsc> kabina = new ArrayList<>();
        int nrRzedu = 1;
        nrRzedu = dodajRzedyKlasy(kabina, nrRzedu, "Business", 2, miejscaBusiness, lewaKolumny, prawaKolumny);
        dodajRzedyKlasy(kabina, nrRzedu, "Economy", 1, miejscaEconomy, lewaKolumny, prawaKolumny);
        return kabina;
    }

    private int dodajRzedyKlasy(List<RzadMiejsc> kabina,
                                int startRzad,
                                String nazwaKlasy,
                                Integer klasaId,
                                int liczbaMiejsc,
                                List<String> lewaKolumny,
                                List<String> prawaKolumny) {
        int miejscWRzedzie = lewaKolumny.size() + prawaKolumny.size();
        int pozostalo = Math.max(0, liczbaMiejsc);
        int nrRzedu = startRzad;
        while (pozostalo > 0) {
            int wRzedzie = Math.min(pozostalo, miejscWRzedzie);
            int ileLewa = Math.min(wRzedzie, lewaKolumny.size());
            int ilePrawa = wRzedzie - ileLewa;
            String prefix = String.format("%02d", nrRzedu);
            kabina.add(new RzadMiejsc(
                    nrRzedu, nazwaKlasy, klasaId,
                    lewaKolumny.subList(0, ileLewa).stream().map(c -> prefix + c).toList(),
                    prawaKolumny.subList(0, ilePrawa).stream().map(c -> prefix + c).toList()
            ));
            pozostalo -= wRzedzie;
            nrRzedu++;
        }
        return nrRzedu;
    }

    public boolean czyLotDostepnyDoSprzedazy(Lot lot) {
        return lot != null && ("P".equalsIgnoreCase(lot.getStatusLotu()) || "S".equalsIgnoreCase(lot.getStatusLotu()));
    }

    public String walidujWyborMiejsca(Lot lot,
                                      Integer klasaId,
                                      String miejsceUpper,
                                      List<Bilet> biletyLotu,
                                      Integer wykluczonyBiletId) {
        List<RzadMiejsc> kabina = zbudujMapeKabiny(lot.getSamolot().getTypSamolotu());
        RzadMiejsc dopasowanyRzad = kabina.stream()
                .filter(r -> r.lewaStrona().contains(miejsceUpper) || r.prawaStrona().contains(miejsceUpper))
                .findFirst()
                .orElse(null);

        if (dopasowanyRzad == null) {
            return "Miejsce " + miejsceUpper + " nie istnieje w samolocie "
                    + lot.getSamolot().getTypSamolotu().getProducent() + " " + lot.getSamolot().getTypSamolotu().getModel() + ".";
        }
        if (!dopasowanyRzad.klasaId().equals(klasaId)) {
            return "Miejsce " + miejsceUpper + " należy do strefy " + dopasowanyRzad.klasaNazwa()
                    + ". Wybierz fotel z odpowiedniej strefy lub zmień klasę podróży.";
        }
        boolean zajete = biletyLotu.stream()
                .anyMatch(b -> (wykluczonyBiletId == null || !b.getId().equals(wykluczonyBiletId))
                        && b.getNrMiejsca().equalsIgnoreCase(miejsceUpper));
        if (zajete) {
            return "Miejsce " + miejsceUpper + " jest już zajęte w tym locie. Wybierz inny fotel.";
        }
        return null;
    }

    public BigDecimal obliczCeneBiletu(int dystansKm, String nazwaKlasy) {
        Cennik c = pobierzCennik();
        double base = c.getStawkaBazowa() + dystansKm * c.getStawkaZaKm();
        if ("Business".equalsIgnoreCase(nazwaKlasy)) {
            base *= c.getMnoznikBusiness();
        }
        return BigDecimal.valueOf(Math.round(base * 100.0) / 100.0);
    }

    public double obliczCeneBazowa(int dystansKm) {
        Cennik c = pobierzCennik();
        double base = c.getStawkaBazowa() + dystansKm * c.getStawkaZaKm();
        return Math.round(base * 100.0) / 100.0;
    }

    public Optional<Integer> obliczDystansKm(String iataOdlot, String iataPrzylot) {
        if (iataOdlot == null || iataPrzylot == null) return Optional.empty();
        double[] p1 = WSPOLRZEDNE_LOTNISK.get(iataOdlot.trim().toUpperCase());
        double[] p2 = WSPOLRZEDNE_LOTNISK.get(iataPrzylot.trim().toUpperCase());
        if (p1 == null || p2 == null) return Optional.empty();

        double dLat = Math.toRadians(p2[0] - p1[0]);
        double dLon = Math.toRadians(p2[1] - p1[1]);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(p1[0])) * Math.cos(Math.toRadians(p2[0]))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Optional.of(Math.max(1, (int) Math.round(6371.0 * c)));
    }

    public int obliczStandardowyCzasLotuMin(int dystansKm) {
        return Math.max(20, (int) Math.round((dystansKm / 820.0) * 60.0) + 25);
    }

    public int parsujOffsetUtc(String strefa) {
        if (strefa == null || strefa.isBlank()) return 0;
        String clean = strefa.toUpperCase().replace("UTC", "").replace("GMT", "").trim();
        if (clean.isEmpty()) return 0;
        try {
            return Integer.parseInt(clean.replace("+", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public LocalDateTime toUtc(LocalDateTime localTime, String strefa) {
        return localTime.minusHours(parsujOffsetUtc(strefa));
    }

    public boolean czyLotyKoliduja(LocalDateTime start1, String strefaStart1,
                                   LocalDateTime end1, String strefaEnd1,
                                   LocalDateTime start2, String strefaStart2,
                                   LocalDateTime end2, String strefaEnd2,
                                   int buforMin) {
        LocalDateTime s1 = toUtc(start1, strefaStart1);
        LocalDateTime e1 = toUtc(end1, strefaEnd1);
        LocalDateTime s2 = toUtc(start2, strefaStart2);
        LocalDateTime e2 = toUtc(end2, strefaEnd2);
        return s1.isBefore(e2.plusMinutes(buforMin)) && s2.isBefore(e1.plusMinutes(buforMin));
    }

    public Optional<Lot> znajdzKonfliktSamolotu(Integer samolotId,
                                                LocalDateTime odlot,
                                                LocalDateTime przylot,
                                                Trasa trasa,
                                                Integer wykluczonyLotId,
                                                List<Lot> wszystkieLoty) {
        String sOdlot = trasa.getLotniskoOdlotu().getStrefaCzasowa();
        String sPrzylot = trasa.getLotniskoPrzylotu().getStrefaCzasowa();
        return wszystkieLoty.stream()
                .filter(l -> !Objects.equals(l.getId(), wykluczonyLotId))
                .filter(l -> !"L".equalsIgnoreCase(l.getStatusLotu()) && !"O".equalsIgnoreCase(l.getStatusLotu()))
                .filter(l -> l.getSamolot() != null && l.getSamolot().getId().equals(samolotId))
                .filter(l -> czyLotyKoliduja(
                        odlot, sOdlot, przylot, sPrzylot,
                        l.getPlanowanyOdlot(), l.getTrasa().getLotniskoOdlotu().getStrefaCzasowa(),
                        l.getPlanowanyPrzylot(), l.getTrasa().getLotniskoPrzylotu().getStrefaCzasowa(),
                        BUFOR_OPERACYJNY_MIN))
                .findFirst();
    }

    public List<String> sprawdzKonfliktyZalogi(List<Pracownik> kandydaci,
                                               LocalDateTime odlot,
                                               LocalDateTime przylot,
                                               Trasa trasa,
                                               Integer wykluczonyLotId,
                                               List<Lot> wszystkieLoty) {
        List<String> konflikty = new ArrayList<>();
        if (kandydaci == null || kandydaci.isEmpty()) {
            return konflikty;
        }
        String sOdlot = trasa.getLotniskoOdlotu().getStrefaCzasowa();
        String sPrzylot = trasa.getLotniskoPrzylotu().getStrefaCzasowa();

        for (Pracownik k : kandydaci) {
            for (Lot l : wszystkieLoty) {
                if (Objects.equals(l.getId(), wykluczonyLotId)) continue;
                if ("L".equalsIgnoreCase(l.getStatusLotu()) || "O".equalsIgnoreCase(l.getStatusLotu())) continue;
                boolean przypisany = l.getZaloga().stream().anyMatch(z -> z.getId().equals(k.getId()));
                if (!przypisany) continue;

                boolean koliduje = czyLotyKoliduja(
                        odlot, sOdlot, przylot, sPrzylot,
                        l.getPlanowanyOdlot(), l.getTrasa().getLotniskoOdlotu().getStrefaCzasowa(),
                        l.getPlanowanyPrzylot(), l.getTrasa().getLotniskoPrzylotu().getStrefaCzasowa(),
                        BUFOR_OPERACYJNY_MIN
                );
                if (koliduje) {
                    konflikty.add(k.getImie() + " " + k.getNazwisko()
                            + " jest już przypisany do lotu " + l.getNumerLotu()
                            + " (" + l.getPlanowanyOdlot().format(FORMATTER)
                            + "–" + l.getPlanowanyPrzylot().format(DateTimeFormatter.ofPattern("HH:mm")) + ")");
                }
            }
        }
        return konflikty;
    }

    public List<Pracownik> dobierzDostepnaZaloge(TypSamolotu typ,
                                                 LocalDateTime odlot,
                                                 LocalDateTime przylot,
                                                 Trasa trasa,
                                                 Integer wykluczonyLotId,
                                                 List<Pracownik> wszyscyPracownicy,
                                                 List<Lot> wszystkieLoty) {
        int wymagana = typ.getWymaganaZaloga() != null && typ.getWymaganaZaloga() > 0 ? typ.getWymaganaZaloga() : 3;

        List<Pracownik> dostepni = wszyscyPracownicy.stream()
                .filter(p -> {
                    String rola = p.getAktualneStanowisko().toLowerCase();
                    return !rola.contains("inzynier") && !rola.contains("inżynier");
                })
                .filter(p -> sprawdzKonfliktyZalogi(List.of(p), odlot, przylot, trasa, wykluczonyLotId, wszystkieLoty).isEmpty())
                .toList();

        List<Pracownik> wybrani = new ArrayList<>();

        dostepni.stream()
                .filter(p -> p.getAktualneStanowisko().toLowerCase().contains("kapitan"))
                .findFirst()
                .ifPresent(wybrani::add);

        if (wybrani.size() < wymagana) {
            dostepni.stream()
                    .filter(p -> p.getAktualneStanowisko().toLowerCase().contains("oficer"))
                    .filter(p -> wybrani.stream().noneMatch(w -> w.getId().equals(p.getId())))
                    .findFirst()
                    .ifPresent(wybrani::add);
        }

        for (Pracownik p : dostepni) {
            if (wybrani.size() >= wymagana) break;
            if (wybrani.stream().noneMatch(w -> w.getId().equals(p.getId()))
                    && p.getAktualneStanowisko().toLowerCase().contains("steward")) {
                wybrani.add(p);
            }
        }

        for (Pracownik p : dostepni) {
            if (wybrani.size() >= wymagana) break;
            if (wybrani.stream().noneMatch(w -> w.getId().equals(p.getId()))) {
                wybrani.add(p);
            }
        }

        return wybrani;
    }

    public String walidujZalogeDoStartu(List<Pracownik> zaloga) {
        if (zaloga == null || zaloga.isEmpty()) {
            return "BLOKADA R5: Lot nie może wystartować (status T) bez kompletnej załogi (wymagany Kapitan, Pierwszy Oficer oraz min. 1 Steward).";
        }
        boolean maKapitana = zaloga.stream().anyMatch(p -> p.getAktualneStanowisko().toLowerCase().contains("kapitan"));
        boolean maOficera = zaloga.stream().anyMatch(p -> p.getAktualneStanowisko().toLowerCase().contains("oficer"));
        boolean maStewarda = zaloga.stream().anyMatch(p -> {
            String r = p.getAktualneStanowisko().toLowerCase();
            return r.contains("steward") || r.contains("szef pokladu") || r.contains("szef pokładu");
        });
        if (!maKapitana || !maOficera || !maStewarda) {
            return "BLOKADA R5: Lot nie może wystartować (status T) bez kompletnej załogi (wymagany Kapitan, Pierwszy Oficer oraz min. 1 Steward).";
        }
        return null;
    }

    public double zastosujZmianeStatusuLotu(Lot lot, String poprzedniStatus, String nowyStatus) {
        lot.setStatusLotu(nowyStatus);
        if ("T".equals(nowyStatus) && lot.getRzeczywistyOdlot() == null) {
            lot.setRzeczywistyOdlot(LocalDateTime.now());
            return 0.0;
        }
        if ("L".equals(nowyStatus) && !"L".equalsIgnoreCase(poprzedniStatus)) {
            if (lot.getRzeczywistyOdlot() == null) {
                lot.setRzeczywistyOdlot(lot.getPlanowanyOdlot());
                lot.setRzeczywistyPrzylot(lot.getPlanowanyPrzylot());
            } else if (lot.getRzeczywistyPrzylot() == null) {
                LocalDateTime now = LocalDateTime.now();
                lot.setRzeczywistyPrzylot(now.isAfter(lot.getRzeczywistyOdlot()) ? now : lot.getRzeczywistyOdlot().plusSeconds(1));
            }
            LocalDateTime utcStart = toUtc(lot.getRzeczywistyOdlot(), lot.getTrasa().getLotniskoOdlotu().getStrefaCzasowa());
            LocalDateTime utcKoniec = toUtc(lot.getRzeczywistyPrzylot(), lot.getTrasa().getLotniskoPrzylotu().getStrefaCzasowa());
            long minuty = Duration.between(utcStart, utcKoniec).toMinutes();
            if (minuty < 15 || minuty > 24 * 60) {
                minuty = lot.getTrasa().getStandardowyCzasLotu();
            }
            double dodaneGodziny = Math.round((minuty / 60.0) * 10.0) / 10.0;
            double aktualny = lot.getSamolot().getWylataneGodziny() != null ? lot.getSamolot().getWylataneGodziny() : 0.0;
            lot.getSamolot().setWylataneGodziny(Math.round((aktualny + dodaneGodziny) * 10.0) / 10.0);
            return dodaneGodziny;
        }
        return 0.0;
    }

    public Integer rozwiazLubUtworzPoczte(String kodPocztowy, String miasto, Integer domyslneIdPoczty) {
        if (kodPocztowy == null || kodPocztowy.isBlank()) {
            return domyslneIdPoczty != null ? domyslneIdPoczty : 1;
        }
        String clean = kodPocztowy.trim().toUpperCase();
        String kod = clean.length() > 10 ? clean.substring(0, 10) : clean;
        return pocztaRepository.findByKodPocztowyIgnoreCase(kod)
                .map(Poczta::getId)
                .orElseGet(() -> pocztaRepository.save(new Poczta(kod, miasto != null && !miasto.isBlank() ? miasto.trim() : kod)).getId());
    }

    public Integer rozwiazKrajId(Integer krajId, Integer domyslneIdKraju) {
        if (krajId != null && krajRepository.existsById(krajId)) {
            return krajId;
        }
        return domyslneIdKraju != null ? domyslneIdKraju : 1;
    }

    public boolean czyPoprawnaPrzesiadka(Lot lot1, Lot lot2) {
        if (lot1 == null || lot2 == null || lot1.getId() == null || lot2.getId() == null) return false;
        if (!czyLotDostepnyDoSprzedazy(lot1) || !czyLotDostepnyDoSprzedazy(lot2)) return false;
        if (lot1.getId().equals(lot2.getId())) return false;
        if (lot1.getTrasa() == null || lot2.getTrasa() == null) return false;

        Integer l1Start = lot1.getTrasa().getLotniskoOdlotu().getId();
        Integer l1Koniec = lot1.getTrasa().getLotniskoPrzylotu().getId();
        Integer l2Start = lot2.getTrasa().getLotniskoOdlotu().getId();
        Integer l2Koniec = lot2.getTrasa().getLotniskoPrzylotu().getId();

        if (!l1Koniec.equals(l2Start) || l1Start.equals(l2Koniec)) return false;

        long mins = Duration.between(lot1.getPlanowanyPrzylot(), lot2.getPlanowanyOdlot()).toMinutes();
        return mins >= MIN_PRZESIADKA_MIN && mins <= MAX_PRZESIADKA_MIN;
    }

    public List<PolaczenieZPrzesiadka> szukajPolaczenZPrzesiadka(Integer odlotId,
                                                                Integer przylotId,
                                                                LocalDate data,
                                                                List<Lot> wszystkieLoty) {
        if (odlotId == null || przylotId == null || odlotId.equals(przylotId)) {
            return List.of();
        }

        List<Lot> pierwszeOdcinki = wszystkieLoty.stream()
                .filter(this::czyLotDostepnyDoSprzedazy)
                .filter(l -> l.getTrasa().getLotniskoOdlotu().getId().equals(odlotId))
                .filter(l -> data == null || l.getPlanowanyOdlot().toLocalDate().equals(data))
                .toList();

        List<Lot> drugieOdcinki = wszystkieLoty.stream()
                .filter(this::czyLotDostepnyDoSprzedazy)
                .filter(l -> l.getTrasa().getLotniskoPrzylotu().getId().equals(przylotId))
                .toList();

        List<PolaczenieZPrzesiadka> wyniki = new ArrayList<>();
        for (Lot l1 : pierwszeOdcinki) {
            for (Lot l2 : drugieOdcinki) {
                if (!czyPoprawnaPrzesiadka(l1, l2)) continue;

                long czasPrzesiadki = Duration.between(l1.getPlanowanyPrzylot(), l2.getPlanowanyOdlot()).toMinutes();
                LocalDateTime utcStart = toUtc(l1.getPlanowanyOdlot(), l1.getTrasa().getLotniskoOdlotu().getStrefaCzasowa());
                LocalDateTime utcKoniec = toUtc(l2.getPlanowanyPrzylot(), l2.getTrasa().getLotniskoPrzylotu().getStrefaCzasowa());
                long lacznyCzas = Duration.between(utcStart, utcKoniec).toMinutes();
                int lacznyDystans = l1.getTrasa().getDystansKm() + l2.getTrasa().getDystansKm();
                double cenaOd = obliczCeneBazowa(l1.getTrasa().getDystansKm()) + obliczCeneBazowa(l2.getTrasa().getDystansKm());

                wyniki.add(new PolaczenieZPrzesiadka(
                        l1, l2,
                        l1.getTrasa().getLotniskoPrzylotu(),
                        czasPrzesiadki,
                        lacznyCzas,
                        lacznyDystans,
                        Math.round(cenaOd * 100.0) / 100.0
                ));
            }
        }

        wyniki.sort(Comparator
                .comparing((PolaczenieZPrzesiadka p) -> p.lot1().getPlanowanyOdlot())
                .thenComparingLong(PolaczenieZPrzesiadka::lacznyCzasPodrozyMin));
        return wyniki;
    }
}
