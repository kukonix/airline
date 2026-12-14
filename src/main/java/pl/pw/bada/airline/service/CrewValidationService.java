package pl.pw.bada.airline.service;

import org.springframework.stereotype.Service;
import pl.pw.bada.airline.model.Stanowisko;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class CrewValidationService {

    private static final int[] PESEL_WEIGHTS = {1, 3, 7, 9, 1, 3, 7, 9, 1, 3};
    private static final Pattern PESEL_PATTERN = Pattern.compile("^\\d{11}$");
    private static final Pattern FIRST_NAME_PATTERN = Pattern.compile("^[\\p{L}][\\p{L}\\s'\\-]{1,29}$");
    private static final Pattern LAST_NAME_PATTERN = Pattern.compile("^[\\p{L}][\\p{L}\\s'\\-]{1,39}$");
    private static final Pattern HOUSE_NUMBER_PATTERN = Pattern.compile("^[0-9A-Za-z/\\-\\s]{1,10}$");
    private static final Pattern CONTAINS_DIGIT_PATTERN = Pattern.compile(".*\\d.*");
    private static final Pattern LICENSE_PATTERN = Pattern.compile("^(ATPL|CPL|MPL|CC|CCA|AML)-[A-Z]{2}-\\d{4,6}$");
    private static final DateTimeFormatter EU_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    public record ValidationResult(boolean valid,
                                   String errorMessage,
                                   LocalDate resolvedBirthDate,
                                   String normalizedPesel,
                                   String normalizedLicense) {
        public static ValidationResult ok(LocalDate resolvedBirthDate, String normalizedPesel, String normalizedLicense) {
            return new ValidationResult(true, null, resolvedBirthDate, normalizedPesel, normalizedLicense);
        }

        public static ValidationResult error(String message) {
            return new ValidationResult(false, message, null, null, null);
        }
    }

    public Optional<LocalDate> wyodrebnijDateZPesel(String pesel) {
        if (pesel == null) {
            return Optional.empty();
        }
        String trimmed = pesel.trim();
        if (!PESEL_PATTERN.matcher(trimmed).matches()) {
            return Optional.empty();
        }

        int sum = 0;
        for (int i = 0; i < 10; i++) {
            sum += (trimmed.charAt(i) - '0') * PESEL_WEIGHTS[i];
        }
        int expectedControl = (10 - (sum % 10)) % 10;
        int actualControl = trimmed.charAt(10) - '0';
        if (expectedControl != actualControl) {
            return Optional.empty();
        }

        int yy = Integer.parseInt(trimmed.substring(0, 2));
        int mm = Integer.parseInt(trimmed.substring(2, 4));
        int dd = Integer.parseInt(trimmed.substring(4, 6));

        int century;
        int month;
        if (mm >= 1 && mm <= 12) {
            century = 1900;
            month = mm;
        } else if (mm >= 21 && mm <= 32) {
            century = 2000;
            month = mm - 20;
        } else if (mm >= 41 && mm <= 52) {
            century = 2100;
            month = mm - 40;
        } else if (mm >= 61 && mm <= 72) {
            century = 2200;
            month = mm - 60;
        } else if (mm >= 81 && mm <= 92) {
            century = 1800;
            month = mm - 80;
        } else {
            return Optional.empty();
        }

        try {
            return Optional.of(LocalDate.of(century + yy, month, dd));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    public boolean czyPoprawnyPesel(String pesel) {
        return wyodrebnijDateZPesel(pesel).isPresent();
    }

    public Optional<String> walidujLicencje(String nrLicencji, String nazwaStanowiska) {
        String role = nazwaStanowiska == null ? "" : nazwaStanowiska.toLowerCase(Locale.ROOT);
        String lic = (nrLicencji == null || nrLicencji.isBlank()) ? null : nrLicencji.trim().toUpperCase(Locale.ROOT);

        if (lic != null && lic.length() > 30) {
            return Optional.of("Numer licencji lotniczej nie może przekraczać 30 znaków.");
        }

        if (role.contains("kapitan")) {
            if (lic == null) {
                return Optional.of("Kapitan musi posiadać numer licencji lotniczej (format: ATPL-XX-0000).");
            }
            if (!LICENSE_PATTERN.matcher(lic).matches() || !lic.startsWith("ATPL-")) {
                return Optional.of("Kapitan musi posiadać licencję ATPL w formacie ATPL-XX-0000 (np. ATPL-PL-1001).");
            }
            return Optional.empty();
        }

        if (role.contains("oficer")) {
            if (lic == null) {
                return Optional.of("Pierwszy Oficer musi posiadać numer licencji lotniczej (CPL/MPL/ATPL-XX-0000).");
            }
            if (!LICENSE_PATTERN.matcher(lic).matches()
                    || !(lic.startsWith("CPL-") || lic.startsWith("MPL-") || lic.startsWith("ATPL-"))) {
                return Optional.of("Pierwszy Oficer musi posiadać licencję CPL, MPL lub ATPL w formacie XXX-XX-0000.");
            }
            return Optional.empty();
        }

        if (role.contains("steward")) {
            if (lic == null) {
                return Optional.of("Steward / personel pokładowy musi posiadać certyfikat załogi (format: CC-XX-0000 lub CCA-XX-0000).");
            }
            if (!LICENSE_PATTERN.matcher(lic).matches()
                    || !(lic.startsWith("CC-") || lic.startsWith("CCA-"))) {
                return Optional.of("Steward musi posiadać certyfikat CC lub CCA w formacie CC-XX-0000 (np. CC-PL-5512).");
            }
            return Optional.empty();
        }

        if (role.contains("inżynier") || role.contains("inzynier")) {
            if (lic != null && (!LICENSE_PATTERN.matcher(lic).matches() || !lic.startsWith("AML-"))) {
                return Optional.of("Dla Inżyniera Obsługi licencja jest opcjonalna, ale jeśli podana, musi mieć format AML-XX-0000.");
            }
            return Optional.empty();
        }

        if (lic != null && !LICENSE_PATTERN.matcher(lic).matches()) {
            return Optional.of("Nieprawidłowy format numeru licencji lotniczej (oczekiwano np. ATPL-PL-1001).");
        }
        return Optional.empty();
    }

    public ValidationResult walidujNowegoPracownika(String imie,
                                                    String nazwisko,
                                                    String pesel,
                                                    String dataUrodzeniaRaw,
                                                    String nrLicencji,
                                                    Stanowisko stanowisko,
                                                    String miasto,
                                                    String ulica,
                                                    String numerDomu,
                                                    LocalDate today) {
        String trimmedImie = imie == null ? "" : imie.trim();
        if (!FIRST_NAME_PATTERN.matcher(trimmedImie).matches()) {
            return ValidationResult.error("Imię musi mieć od 2 do 30 znaków i zawierać wyłącznie litery.");
        }

        String trimmedNazwisko = nazwisko == null ? "" : nazwisko.trim();
        if (!LAST_NAME_PATTERN.matcher(trimmedNazwisko).matches()) {
            return ValidationResult.error("Nazwisko musi mieć od 2 do 40 znaków i zawierać wyłącznie litery.");
        }

        String trimmedMiasto = miasto == null ? "" : miasto.trim();
        if (trimmedMiasto.length() < 2 || trimmedMiasto.length() > 50) {
            return ValidationResult.error("Miasto musi mieć od 2 do 50 znaków.");
        }

        String trimmedUlica = ulica == null ? "" : ulica.trim();
        if (trimmedUlica.length() < 2 || trimmedUlica.length() > 60) {
            return ValidationResult.error("Ulica musi mieć od 2 do 60 znaków.");
        }

        String trimmedNumerDomu = numerDomu == null ? "" : numerDomu.trim();
        if (!HOUSE_NUMBER_PATTERN.matcher(trimmedNumerDomu).matches()
                || !CONTAINS_DIGIT_PATTERN.matcher(trimmedNumerDomu).matches()) {
            return ValidationResult.error("Numer domu musi mieć od 1 do 10 znaków i zawierać cyfrę.");
        }

        String normalizedPesel = (pesel == null || pesel.isBlank()) ? null : pesel.trim();
        LocalDate peselDate = null;
        if (normalizedPesel != null) {
            Optional<LocalDate> extracted = wyodrebnijDateZPesel(normalizedPesel);
            if (extracted.isEmpty()) {
                return ValidationResult.error("Nieprawidłowy numer PESEL (wymagane 11 cyfr, poprawna data i suma kontrolna).");
            }
            peselDate = extracted.get();
        }

        LocalDate birthDate = null;
        if (dataUrodzeniaRaw != null && !dataUrodzeniaRaw.isBlank()) {
            try {
                birthDate = parseBirthDate(dataUrodzeniaRaw.trim());
            } catch (DateTimeParseException e) {
                return ValidationResult.error("Nieprawidłowy format daty urodzenia (oczekiwano dd/mm/rrrr).");
            }
        }

        if (peselDate != null && birthDate == null) {
            birthDate = peselDate;
        } else if (peselDate != null && !birthDate.equals(peselDate)) {
            return ValidationResult.error("Podana data urodzenia nie zgadza się z datą zakodowaną w numerze PESEL.");
        } else if (birthDate == null) {
            return ValidationResult.error("Podaj datę urodzenia (lub poprawny numer PESEL).");
        }

        if (birthDate.isAfter(today)) {
            return ValidationResult.error("Data urodzenia nie może być z przyszłości.");
        }

        int age = Period.between(birthDate, today).getYears();
        String role = stanowisko.getNazwa() == null ? "" : stanowisko.getNazwa().toLowerCase(Locale.ROOT);
        if (role.contains("kapitan")) {
            if (age < 21) {
                return ValidationResult.error("Kapitan musi mieć ukończone co najmniej 21 lat (wymóg licencji ATPL).");
            }
            if (age > 65) {
                return ValidationResult.error("Piloci liniowi nie mogą mieć więcej niż 65 lat (limit ICAO/EASA).");
            }
        } else if (role.contains("oficer")) {
            if (age < 18) {
                return ValidationResult.error("Pierwszy Oficer musi być pełnoletni (min. 18 lat).");
            }
            if (age > 65) {
                return ValidationResult.error("Piloci liniowi nie mogą mieć więcej niż 65 lat (limit ICAO/EASA).");
            }
        } else {
            if (age < 18) {
                return ValidationResult.error("Pracownik musi być pełnoletni (min. 18 lat).");
            }
            if (age > 75) {
                return ValidationResult.error("Nieprawidłowy wiek pracownika (maks. 75 lat).");
            }
        }

        Optional<String> licError = walidujLicencje(nrLicencji, stanowisko.getNazwa());
        if (licError.isPresent()) {
            return ValidationResult.error(licError.get());
        }

        String normalizedLicense = (nrLicencji == null || nrLicencji.isBlank())
                ? null : nrLicencji.trim().toUpperCase(Locale.ROOT);

        return ValidationResult.ok(birthDate, normalizedPesel, normalizedLicense);
    }

    private LocalDate parseBirthDate(String raw) {
        return raw.contains("/") ? LocalDate.parse(raw, EU_DATE_FORMAT) : LocalDate.parse(raw);
    }
}
