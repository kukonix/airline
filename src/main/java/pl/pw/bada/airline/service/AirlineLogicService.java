package pl.pw.bada.airline.service;

import org.springframework.stereotype.Service;
import pl.pw.bada.airline.controller.AdminController;
import pl.pw.bada.airline.model.*;
import pl.pw.bada.airline.repository.KonfiguracjaMiejscRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class AirlineLogicService {

    private static final int BUFOR_OPERACYJNY_MIN = 30;
    private static final int MIN_PRZESIADKA_MIN = 45;
    private static final int MAX_PRZESIADKA_MIN = 24 * 60;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public record RzadMiejsc(int numerRzedu, String klasaNazwa, Integer klasaId, List<String> lewaStrona, List<String> prawaStrona) {}

    public record PolaczenieZPrzesiadka(Lot lot1,
                                        Lot lot2,
                                        Lotnisko lotniskoPrzesiadki,
                                        long czasPrzesiadkiMin,
                                        long lacznyCzasPodrozyMin,
                                        int lacznyDystansKm,
                                        double cenaOd) {}

    private final KonfiguracjaMiejscRepository konfiguracjaMiejscRepository;

    public AirlineLogicService(KonfiguracjaMiejscRepository konfiguracjaMiejscRepository) {
        this.konfiguracjaMiejscRepository = konfiguracjaMiejscRepository;
    }

    public List<RzadMiejsc> zbudujMapeKabiny(TypSamolotu typ) {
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

        List<RzadMiejsc> kabina = new ArrayList<>();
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

    public BigDecimal obliczCeneBiletu(int dystansKm, String nazwaKlasy) {
        double base = AdminController.STAWKA_BAZOWA_PLN + dystansKm * AdminController.STAWKA_ZA_KM_PLN;
        if ("Business".equalsIgnoreCase(nazwaKlasy)) {
            base *= AdminController.MNOZNIK_BUSINESS;
        }
        return BigDecimal.valueOf(Math.round(base * 100.0) / 100.0);
    }

    public double obliczCeneBazowa(int dystansKm) {
        double base = AdminController.STAWKA_BAZOWA_PLN + dystansKm * AdminController.STAWKA_ZA_KM_PLN;
        return Math.round(base * 100.0) / 100.0;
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
                .filter(l -> wykluczonyLotId == null || !l.getId().equals(wykluczonyLotId))
                .filter(l -> !"L".equalsIgnoreCase(l.getStatusLotu()))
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
                if (wykluczonyLotId != null && l.getId().equals(wykluczonyLotId)) continue;
                if ("L".equalsIgnoreCase(l.getStatusLotu())) continue;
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

    public boolean czyPoprawnaPrzesiadka(Lot lot1, Lot lot2) {
        if (lot1 == null || lot2 == null || lot1.getId() == null || lot2.getId() == null) return false;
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
                .filter(l -> l.getTrasa().getLotniskoOdlotu().getId().equals(odlotId))
                .filter(l -> data == null || l.getPlanowanyOdlot().toLocalDate().equals(data))
                .toList();

        List<Lot> drugieOdcinki = wszystkieLoty.stream()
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
