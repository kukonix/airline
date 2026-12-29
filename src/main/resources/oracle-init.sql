-- Inicjalizacja bazy Oracle Database dla aplikacji BADA Airlines
-- Zgodne ze sprawozdaniem Etapu 1 (18 tabel, 19 indeksów, 2 wyzwalacze R2/R5) + rozszerzenia aplikacji (Haslo, TIMESTAMP, sekwencje SEQ_*)

-- 1. Tabele słownikowe i adresowe
CREATE TABLE Kraje (
    ID_kraju INTEGER      NOT NULL,
    Nazwa    VARCHAR2(60) NOT NULL,
    Kod_ISO  CHAR(2)      NOT NULL,
    CONSTRAINT PK_Kraje PRIMARY KEY (ID_kraju),
    CONSTRAINT UQ_Kraje_Nazwa UNIQUE (Nazwa),
    CONSTRAINT UQ_Kraje_ISO UNIQUE (Kod_ISO)
);

CREATE TABLE Poczty (
    ID_poczty    INTEGER      NOT NULL,
    Kod_pocztowy VARCHAR2(10) NOT NULL,
    Poczta       VARCHAR2(60) NOT NULL,
    CONSTRAINT PK_Poczty PRIMARY KEY (ID_poczty),
    CONSTRAINT UQ_Poczty_Kod UNIQUE (Kod_pocztowy)
);

CREATE TABLE Adresy (
    ID_adresu        INTEGER      NOT NULL,
    Ulica            VARCHAR2(60) NOT NULL,
    Numer_domu       VARCHAR2(10) NOT NULL,
    Numer_mieszkania VARCHAR2(10),
    Miasto           VARCHAR2(50) NOT NULL,
    ID_poczty        INTEGER      NOT NULL,
    ID_kraju         INTEGER      NOT NULL,
    CONSTRAINT PK_Adresy PRIMARY KEY (ID_adresu),
    CONSTRAINT FK_Adresy_Poczty FOREIGN KEY (ID_poczty) REFERENCES Poczty (ID_poczty),
    CONSTRAINT FK_Adresy_Kraje FOREIGN KEY (ID_kraju) REFERENCES Kraje (ID_kraju)
);

-- 2. Lotniska i trasy
CREATE TABLE Lotniska (
    ID_lotniska    INTEGER       NOT NULL,
    Kod_IATA       CHAR(3)       NOT NULL,
    Kod_ICAO       CHAR(4)       NOT NULL,
    Nazwa          VARCHAR2(100) NOT NULL,
    Miasto         VARCHAR2(50)  NOT NULL,
    Strefa_czasowa VARCHAR2(10)  NOT NULL,
    Czy_baza       CHAR(1)       NOT NULL,
    ID_kraju       INTEGER       NOT NULL,
    CONSTRAINT PK_Lotniska PRIMARY KEY (ID_lotniska),
    CONSTRAINT UQ_Lotniska_IATA UNIQUE (Kod_IATA),
    CONSTRAINT UQ_Lotniska_ICAO UNIQUE (Kod_ICAO),
    CONSTRAINT CHK_Lotniska_Baza CHECK (Czy_baza IN ('T', 'N')),
    CONSTRAINT FK_Lotniska_Kraje FOREIGN KEY (ID_kraju) REFERENCES Kraje (ID_kraju)
);

CREATE TABLE Trasy (
    ID_trasy              INTEGER      NOT NULL,
    Kod_trasy             VARCHAR2(10) NOT NULL,
    Dystans_km            INTEGER      NOT NULL,
    Standardowy_czas_lotu INTEGER      NOT NULL,
    Czy_aktywna           CHAR(1)      NOT NULL,
    ID_lotniska_odlotu    INTEGER      NOT NULL,
    ID_lotniska_przylotu  INTEGER      NOT NULL,
    CONSTRAINT PK_Trasy PRIMARY KEY (ID_trasy),
    CONSTRAINT UQ_Trasy_Kod UNIQUE (Kod_trasy),
    CONSTRAINT CHK_Trasy_Dystans CHECK (Dystans_km > 0),
    CONSTRAINT CHK_Trasy_Czas CHECK (Standardowy_czas_lotu > 0),
    CONSTRAINT CHK_Trasy_Aktywna CHECK (Czy_aktywna IN ('T', 'N')),
    CONSTRAINT CHK_Trasy_Lotniska CHECK (ID_lotniska_odlotu <> ID_lotniska_przylotu),
    CONSTRAINT FK_Trasy_Odlot FOREIGN KEY (ID_lotniska_odlotu) REFERENCES Lotniska (ID_lotniska),
    CONSTRAINT FK_Trasy_Przylot FOREIGN KEY (ID_lotniska_przylotu) REFERENCES Lotniska (ID_lotniska)
);

-- 3. Flota i konfiguracje miejsc
CREATE TABLE Typy_Samolotow (
    ID_typu             INTEGER      NOT NULL,
    Producent           VARCHAR2(40) NOT NULL,
    Model               VARCHAR2(40) NOT NULL,
    Predkosc_przelotowa INTEGER      NOT NULL,
    Zasieg_km           INTEGER      NOT NULL,
    Wymagana_zaloga     INTEGER      NOT NULL,
    CONSTRAINT PK_Typy_Samolotow PRIMARY KEY (ID_typu),
    CONSTRAINT CHK_Typy_Predkosc CHECK (Predkosc_przelotowa > 0),
    CONSTRAINT CHK_Typy_Zasieg CHECK (Zasieg_km > 0),
    CONSTRAINT CHK_Typy_Zaloga CHECK (Wymagana_zaloga > 0)
);

CREATE TABLE Klasy_Podrozy (
    ID_klasy            INTEGER      NOT NULL,
    Nazwa               VARCHAR2(30) NOT NULL,
    Maksymalny_bagaz_kg INTEGER      NOT NULL,
    Czy_posilek_w_cenie CHAR(1)      NOT NULL,
    CONSTRAINT PK_Klasy_Podrozy PRIMARY KEY (ID_klasy),
    CONSTRAINT UQ_Klasy_Nazwa UNIQUE (Nazwa),
    CONSTRAINT CHK_Klasy_Bagaz CHECK (Maksymalny_bagaz_kg >= 0),
    CONSTRAINT CHK_Klasy_Posilek CHECK (Czy_posilek_w_cenie IN ('T', 'N'))
);

CREATE TABLE Cennik (
    ID_cennika       INTEGER       NOT NULL,
    Stawka_bazowa    NUMBER(10, 2) NOT NULL,
    Stawka_za_km     NUMBER(10, 4) NOT NULL,
    Mnoznik_business NUMBER(6, 2)  NOT NULL,
    CONSTRAINT PK_Cennik PRIMARY KEY (ID_cennika),
    CONSTRAINT CHK_Cennik_Bazowa CHECK (Stawka_bazowa >= 0),
    CONSTRAINT CHK_Cennik_Km CHECK (Stawka_za_km >= 0),
    CONSTRAINT CHK_Cennik_Mnoznik CHECK (Mnoznik_business >= 1)
);

CREATE TABLE Konfiguracje_Miejsc (
    ID_typu       INTEGER NOT NULL,
    ID_klasy      INTEGER NOT NULL,
    Liczba_miejsc INTEGER NOT NULL,
    CONSTRAINT PK_Konfiguracje_Miejsc PRIMARY KEY (ID_typu, ID_klasy),
    CONSTRAINT CHK_Konfig_Miejsca CHECK (Liczba_miejsc > 0),
    CONSTRAINT FK_Konfig_Typy FOREIGN KEY (ID_typu) REFERENCES Typy_Samolotow (ID_typu),
    CONSTRAINT FK_Konfig_Klasy FOREIGN KEY (ID_klasy) REFERENCES Klasy_Podrozy (ID_klasy)
);

CREATE TABLE Samoloty (
    ID_samolotu         INTEGER      NOT NULL,
    Numer_rejestracyjny VARCHAR2(10) NOT NULL,
    Numer_seryjny       VARCHAR2(30) NOT NULL,
    Data_produkcji      DATE         NOT NULL,
    Data_zakupu         DATE         NOT NULL,
    Wylatane_godziny    FLOAT(126)   NOT NULL,
    Status_techniczny   CHAR(1)      NOT NULL,
    ID_typu             INTEGER      NOT NULL,
    CONSTRAINT PK_Samoloty PRIMARY KEY (ID_samolotu),
    CONSTRAINT UQ_Samoloty_Rej UNIQUE (Numer_rejestracyjny),
    CONSTRAINT UQ_Samoloty_Ser UNIQUE (Numer_seryjny),
    CONSTRAINT CHK_Samoloty_Godz CHECK (Wylatane_godziny >= 0),
    CONSTRAINT CHK_Samoloty_Daty CHECK (Data_zakupu >= Data_produkcji),
    CONSTRAINT CHK_Samoloty_Status CHECK (Status_techniczny IN ('A', 'S', 'W')),
    CONSTRAINT FK_Samoloty_Typy FOREIGN KEY (ID_typu) REFERENCES Typy_Samolotow (ID_typu)
);

-- 4. Przeglądy techniczne
CREATE TABLE Typy_Przegladow (
    ID_typu_przegladu INTEGER      NOT NULL,
    Kod               CHAR(1)      NOT NULL,
    Nazwa             VARCHAR2(50) NOT NULL,
    Opis              VARCHAR2(250),
    CONSTRAINT PK_Typy_Przegladow PRIMARY KEY (ID_typu_przegladu),
    CONSTRAINT UQ_Typy_Przegl_Kod UNIQUE (Kod),
    CONSTRAINT CHK_Typy_Przegl_Kod CHECK (Kod IN ('A', 'B', 'C', 'D'))
);

CREATE TABLE Przeglady_Techniczne (
    ID_przegladu      INTEGER       NOT NULL,
    Data_rozpoczecia  DATE          NOT NULL,
    Data_zakonczenia  DATE,
    Koszt             NUMBER(10, 2) NOT NULL,
    Wynik_inspekcji   VARCHAR2(20),
    Opis_usterek      CLOB,
    ID_samolotu       INTEGER       NOT NULL,
    ID_typu_przegladu INTEGER       NOT NULL,
    CONSTRAINT PK_Przeglady_Tech PRIMARY KEY (ID_przegladu),
    CONSTRAINT CHK_Przeglady_Daty CHECK (Data_zakonczenia IS NULL OR Data_zakonczenia >= Data_rozpoczecia),
    CONSTRAINT CHK_Przeglady_Koszt CHECK (Koszt >= 0),
    CONSTRAINT FK_Przeglady_Samoloty FOREIGN KEY (ID_samolotu) REFERENCES Samoloty (ID_samolotu),
    CONSTRAINT FK_Przeglady_Typy FOREIGN KEY (ID_typu_przegladu) REFERENCES Typy_Przegladow (ID_typu_przegladu)
);

-- 5. Loty, pasażerowie, bilety
CREATE TABLE Loty (
    ID_lotu             INTEGER      NOT NULL,
    Numer_lotu          VARCHAR2(10) NOT NULL,
    Planowany_odlot     TIMESTAMP    NOT NULL,
    Planowany_przylot   TIMESTAMP    NOT NULL,
    Rzeczywisty_odlot   TIMESTAMP,
    Rzeczywisty_przylot TIMESTAMP,
    Status_lotu         CHAR(1)      NOT NULL,
    Bramka              VARCHAR2(5),
    ID_trasy            INTEGER      NOT NULL,
    ID_samolotu         INTEGER      NOT NULL,
    CONSTRAINT PK_Loty PRIMARY KEY (ID_lotu),
    CONSTRAINT CHK_Loty_Plan CHECK (Planowany_przylot > Planowany_odlot),
    CONSTRAINT CHK_Loty_Rzecz CHECK (Rzeczywisty_przylot IS NULL OR Rzeczywisty_odlot IS NULL OR Rzeczywisty_przylot > Rzeczywisty_odlot),
    CONSTRAINT CHK_Loty_Status CHECK (Status_lotu IN ('P', 'T', 'L', 'S', 'O')),
    CONSTRAINT FK_Loty_Trasy FOREIGN KEY (ID_trasy) REFERENCES Trasy (ID_trasy),
    CONSTRAINT FK_Loty_Samoloty FOREIGN KEY (ID_samolotu) REFERENCES Samoloty (ID_samolotu)
);

CREATE TABLE Pasazerowie (
    ID_pasazera     INTEGER      NOT NULL,
    Imie            VARCHAR2(30) NOT NULL,
    Nazwisko        VARCHAR2(40) NOT NULL,
    Numer_dokumentu VARCHAR2(20) NOT NULL,
    Data_urodzenia  DATE         NOT NULL,
    Email           VARCHAR2(60) NOT NULL,
    Nr_telefonu     CHAR(15),
    Haslo           VARCHAR2(100),
    ID_adresu       INTEGER      NOT NULL,
    CONSTRAINT PK_Pasazerowie PRIMARY KEY (ID_pasazera),
    CONSTRAINT UQ_Pasazerowie_Dok UNIQUE (Numer_dokumentu),
    CONSTRAINT UQ_Pasazerowie_Email UNIQUE (Email),
    CONSTRAINT FK_Pasazerowie_Adresy FOREIGN KEY (ID_adresu) REFERENCES Adresy (ID_adresu)
);

CREATE TABLE Bilety (
    ID_biletu   INTEGER       NOT NULL,
    Nr_miejsca  VARCHAR2(5)   NOT NULL,
    Cena        NUMBER(10, 2) NOT NULL,
    Data_zakupu DATE          NOT NULL,
    ID_lotu     INTEGER       NOT NULL,
    ID_pasazera INTEGER       NOT NULL,
    ID_klasy    INTEGER       NOT NULL,
    CONSTRAINT PK_Bilety PRIMARY KEY (ID_biletu),
    CONSTRAINT UQ_Bilety_Lot_Miejsce UNIQUE (ID_lotu, Nr_miejsca),
    CONSTRAINT CHK_Bilety_Cena CHECK (Cena > 0),
    CONSTRAINT FK_Bilety_Loty FOREIGN KEY (ID_lotu) REFERENCES Loty (ID_lotu),
    CONSTRAINT FK_Bilety_Pasazerowie FOREIGN KEY (ID_pasazera) REFERENCES Pasazerowie (ID_pasazera),
    CONSTRAINT FK_Bilety_Klasy FOREIGN KEY (ID_klasy) REFERENCES Klasy_Podrozy (ID_klasy)
);

-- 6. Pracownicy i załogi
CREATE TABLE Pracownicy (
    ID_pracownika         INTEGER      NOT NULL,
    Imie                  VARCHAR2(30) NOT NULL,
    Nazwisko              VARCHAR2(40) NOT NULL,
    PESEL                 CHAR(11),
    Data_urodzenia        DATE         NOT NULL,
    Nr_licencji_lotniczej VARCHAR2(30),
    ID_adresu             INTEGER      NOT NULL,
    CONSTRAINT PK_Pracownicy PRIMARY KEY (ID_pracownika),
    CONSTRAINT UQ_Pracownicy_PESEL UNIQUE (PESEL),
    CONSTRAINT FK_Pracownicy_Adresy FOREIGN KEY (ID_adresu) REFERENCES Adresy (ID_adresu)
);

CREATE TABLE Stanowiska (
    ID_stanowiska INTEGER       NOT NULL,
    Nazwa         VARCHAR2(30)  NOT NULL,
    Wynagrodzenie NUMBER(10, 2) NOT NULL,
    CONSTRAINT PK_Stanowiska PRIMARY KEY (ID_stanowiska),
    CONSTRAINT UQ_Stanowiska_Nazwa UNIQUE (Nazwa),
    CONSTRAINT CHK_Stanowiska_Wynag CHECK (Wynagrodzenie > 0)
);

CREATE TABLE Zatrudnienia (
    ID_pracownika INTEGER NOT NULL,
    ID_stanowiska INTEGER NOT NULL,
    Data_od       DATE    NOT NULL,
    Data_do       DATE,
    CONSTRAINT PK_Zatrudnienia PRIMARY KEY (ID_pracownika, ID_stanowiska, Data_od),
    CONSTRAINT CHK_Zatrudnienia_Daty CHECK (Data_do IS NULL OR Data_do >= Data_od),
    CONSTRAINT FK_Zatrudnienia_Prac FOREIGN KEY (ID_pracownika) REFERENCES Pracownicy (ID_pracownika),
    CONSTRAINT FK_Zatrudnienia_Stan FOREIGN KEY (ID_stanowiska) REFERENCES Stanowiska (ID_stanowiska)
);

CREATE TABLE Obsady_Lotow (
    ID_lotu       INTEGER NOT NULL,
    ID_pracownika INTEGER NOT NULL,
    CONSTRAINT PK_Obsady_Lotow PRIMARY KEY (ID_lotu, ID_pracownika),
    CONSTRAINT FK_Obsady_Loty FOREIGN KEY (ID_lotu) REFERENCES Loty (ID_lotu),
    CONSTRAINT FK_Obsady_Pracownicy FOREIGN KEY (ID_pracownika) REFERENCES Pracownicy (ID_pracownika)
);

-- Indeksy (17 FK + 2 daty)
CREATE INDEX IDX_Adresy_Poczta ON Adresy (ID_poczty);
CREATE INDEX IDX_Adresy_Kraj ON Adresy (ID_kraju);
CREATE INDEX IDX_Lotniska_Kraj ON Lotniska (ID_kraju);
CREATE INDEX IDX_Trasy_Odlot ON Trasy (ID_lotniska_odlotu);
CREATE INDEX IDX_Trasy_Przylot ON Trasy (ID_lotniska_przylotu);
CREATE INDEX IDX_Samoloty_Typ ON Samoloty (ID_typu);
CREATE INDEX IDX_Przeglady_Samolot ON Przeglady_Techniczne (ID_samolotu);
CREATE INDEX IDX_Przeglady_Typ ON Przeglady_Techniczne (ID_typu_przegladu);
CREATE INDEX IDX_Loty_Trasa ON Loty (ID_trasy);
CREATE INDEX IDX_Loty_Samolot ON Loty (ID_samolotu);
CREATE INDEX IDX_Pasazerowie_Adres ON Pasazerowie (ID_adresu);
CREATE INDEX IDX_Bilety_Lot ON Bilety (ID_lotu);
CREATE INDEX IDX_Bilety_Pasazer ON Bilety (ID_pasazera);
CREATE INDEX IDX_Bilety_Klasa ON Bilety (ID_klasy);
CREATE INDEX IDX_Pracownicy_Adres ON Pracownicy (ID_adresu);
CREATE INDEX IDX_Zatrudnienia_Stan ON Zatrudnienia (ID_stanowiska);
CREATE INDEX IDX_Obsady_Pracownik ON Obsady_Lotow (ID_pracownika);
CREATE INDEX IDX_Loty_Planowany_Odlot ON Loty (Planowany_odlot);
CREATE INDEX IDX_Bilety_Data_Zakupu ON Bilety (Data_zakupu);

-- Sekwencje dla aplikacji webowej
CREATE SEQUENCE SEQ_ADRESY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_LOTY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_SAMOLOTY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_PASAZEROWIE START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_BILETY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_PRZEGLADY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_LOTNISKA START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_TRASY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_TYPY_SAMOLOTOW START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_PRACOWNICY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE SEQ_POCZTY START WITH 100 INCREMENT BY 1;

-- Wyzwalacze PL/SQL (reguły biznesowe R2 i R5)
CREATE OR REPLACE TRIGGER TRG_Loty_Status_Samolotu
BEFORE INSERT OR UPDATE OF ID_samolotu ON Loty
FOR EACH ROW
DECLARE
    v_status CHAR(1);
BEGIN
    SELECT Status_techniczny INTO v_status
    FROM Samoloty
    WHERE ID_samolotu = :NEW.ID_samolotu;

    IF v_status <> 'A' THEN
        RAISE_APPLICATION_ERROR(-20001, 'Do lotu mozna przypisac wylacznie samolot aktywny (status A).');
    END IF;
END;
/

CREATE OR REPLACE TRIGGER TRG_Loty_Zaloga_Start
BEFORE UPDATE OF Status_lotu ON Loty
FOR EACH ROW
WHEN (NEW.Status_lotu = 'T')
DECLARE
    v_kapitan INTEGER := 0;
    v_oficer  INTEGER := 0;
    v_steward INTEGER := 0;
BEGIN
    SELECT
        COUNT(CASE WHEN s.Nazwa = 'Kapitan' THEN 1 END),
        COUNT(CASE WHEN s.Nazwa = 'Pierwszy Oficer' THEN 1 END),
        COUNT(CASE WHEN s.Nazwa IN ('Steward', 'Szef Pokladu') THEN 1 END)
    INTO v_kapitan, v_oficer, v_steward
    FROM Obsady_Lotow ol
    JOIN Zatrudnienia z ON ol.ID_pracownika = z.ID_pracownika AND z.Data_do IS NULL
    JOIN Stanowiska s ON z.ID_stanowiska = s.ID_stanowiska
    WHERE ol.ID_lotu = :NEW.ID_lotu;

    IF v_kapitan < 1 OR v_oficer < 1 OR v_steward < 1 THEN
        RAISE_APPLICATION_ERROR(-20002, 'Zaloga musi zawierac kapitana, pierwszego oficera i min. jednego stewarda.');
    END IF;
END;
/

-- Dane początkowe (zgodne z data.sql)
INSERT INTO Kraje VALUES (1, 'Polska', 'PL');
INSERT INTO Kraje VALUES (2, 'Wielka Brytania', 'GB');
INSERT INTO Kraje VALUES (3, 'Niemcy', 'DE');
INSERT INTO Kraje VALUES (4, 'Francja', 'FR');
INSERT INTO Kraje VALUES (5, 'Hiszpania', 'ES');
INSERT INTO Kraje VALUES (6, 'Wlochy', 'IT');
INSERT INTO Kraje VALUES (7, 'Stany Zjednoczone', 'US');
INSERT INTO Kraje VALUES (8, 'Czechy', 'CZ');

INSERT INTO Poczty VALUES (1, '00-001', 'Warszawa');
INSERT INTO Poczty VALUES (2, '31-001', 'Krakow');
INSERT INTO Poczty VALUES (3, 'SW1A 1AA', 'Londyn');

INSERT INTO Adresy VALUES (1, 'Marszalkowska', '10', '4', 'Warszawa', 1, 1);
INSERT INTO Adresy VALUES (2, 'Florianska', '22', NULL, 'Krakow', 2, 1);
INSERT INTO Adresy VALUES (3, 'Baker Street', '221B', NULL, 'Londyn', 3, 2);
INSERT INTO Adresy VALUES (4, 'Nowowiejska', '15', '12', 'Warszawa', 1, 1);

INSERT INTO Lotniska VALUES (1, 'WAW', 'EPWA', 'Lotnisko Chopina w Warszawie', 'Warszawa', 'UTC+1', 'T', 1);
INSERT INTO Lotniska VALUES (2, 'KRK', 'EPKK', 'Port Lotniczy Krakow-Balice', 'Krakow', 'UTC+1', 'N', 1);
INSERT INTO Lotniska VALUES (3, 'LHR', 'EGLL', 'London Heathrow Airport', 'Londyn', 'UTC+0', 'N', 2);
INSERT INTO Lotniska VALUES (4, 'FRA', 'EDDF', 'Frankfurt Airport', 'Frankfurt', 'UTC+1', 'N', 3);

INSERT INTO Trasy VALUES (1, 'WAW-LHR', 1450, 165, 'T', 1, 3);
INSERT INTO Trasy VALUES (2, 'WAW-FRA', 890, 115, 'T', 1, 4);
INSERT INTO Trasy VALUES (3, 'KRK-LHR', 1420, 160, 'T', 2, 3);
INSERT INTO Trasy VALUES (4, 'KRK-WAW', 250, 55, 'T', 2, 1);

INSERT INTO Typy_Samolotow VALUES (1, 'Boeing', '737 MAX 8', 839, 6570, 6);
INSERT INTO Typy_Samolotow VALUES (2, 'Embraer', '195', 829, 4260, 4);

INSERT INTO Klasy_Podrozy VALUES (1, 'Economy', 23, 'N');
INSERT INTO Klasy_Podrozy VALUES (2, 'Business', 32, 'T');

INSERT INTO Cennik VALUES (1, 350.00, 0.30, 2.20);

INSERT INTO Konfiguracje_Miejsc VALUES (1, 1, 168);
INSERT INTO Konfiguracje_Miejsc VALUES (1, 2, 18);
INSERT INTO Konfiguracje_Miejsc VALUES (2, 1, 106);
INSERT INTO Konfiguracje_Miejsc VALUES (2, 2, 12);

INSERT INTO Samoloty VALUES (1, 'SP-LVA', 'MSN-44071', DATE '2021-05-10', DATE '2021-06-15', 4520.5, 'A', 1);
INSERT INTO Samoloty VALUES (2, 'SP-LVB', 'MSN-44072', DATE '2022-02-20', DATE '2022-03-01', 3100.0, 'S', 1);
INSERT INTO Samoloty VALUES (3, 'SP-LNA', 'MSN-19000512', DATE '2019-11-05', DATE '2019-12-10', 7840.2, 'A', 2);

INSERT INTO Typy_Przegladow VALUES (1, 'A', 'Przeglad A-check', 'Rutynowa kontrola systemow co 400-600 godzin lotu');
INSERT INTO Typy_Przegladow VALUES (2, 'B', 'Przeglad B-check', 'Przeglad okresowy co 4-6 miesiecy');
INSERT INTO Typy_Przegladow VALUES (3, 'C', 'Przeglad C-check', 'Szczegolowa inspekcja platowca');
INSERT INTO Typy_Przegladow VALUES (4, 'D', 'Przeglad D-check', 'Rewizja generalna maszyny');

INSERT INTO Przeglady_Techniczne VALUES (1, DATE '2026-10-01', DATE '2026-10-02', 18500.00, 'Pozytywny', 'Wymiana uszczelki podwozia', 1, 1);
INSERT INTO Przeglady_Techniczne VALUES (2, DATE '2026-11-15', NULL, 95000.00, 'W trakcie', 'Inspekcja kadluba i awioniki', 2, 3);
INSERT INTO Przeglady_Techniczne VALUES (3, DATE '2026-09-10', DATE '2026-09-12', 24000.00, 'Pozytywny', 'Brak istotnych usterek', 3, 2);

INSERT INTO Loty VALUES (1, 'LO281', TIMESTAMP '2026-11-20 07:30:00', TIMESTAMP '2026-11-20 10:15:00', TIMESTAMP '2026-11-20 07:35:00', TIMESTAMP '2026-11-20 10:10:00', 'L', 'G12', 1, 1);
INSERT INTO Loty VALUES (2, 'LO381', TIMESTAMP '2026-11-22 12:00:00', TIMESTAMP '2026-11-22 13:55:00', NULL, NULL, 'P', 'G04', 2, 3);
INSERT INTO Loty VALUES (3, 'LO285', TIMESTAMP '2026-11-22 16:40:00', TIMESTAMP '2026-11-22 19:20:00', NULL, NULL, 'S', 'G09', 3, 1);
INSERT INTO Loty VALUES (4, 'LO390', TIMESTAMP '2026-11-22 09:30:00', TIMESTAMP '2026-11-22 10:25:00', NULL, NULL, 'P', 'G02', 4, 1);

INSERT INTO Pasazerowie VALUES (1, 'Jan', 'Kowalski', 'EA1234567', DATE '1990-04-12', 'jan.kowalski@example.com', '+48501234567', NULL, 1);
INSERT INTO Pasazerowie VALUES (2, 'Anna', 'Nowak', 'EB7654321', DATE '1995-08-23', 'anna.nowak@example.com', '+48602345678', NULL, 2);
INSERT INTO Pasazerowie VALUES (3, 'John', 'Smith', 'GB9988776', DATE '1985-01-30', 'j.smith@example.co.uk', '+447911123456', NULL, 3);

INSERT INTO Bilety VALUES (1, '12A', 650.00, DATE '2026-10-15', 1, 1, 1);
INSERT INTO Bilety VALUES (2, '02C', 1850.00, DATE '2026-10-18', 1, 2, 2);
INSERT INTO Bilety VALUES (3, '14F', 520.00, DATE '2026-11-01', 2, 3, 1);
INSERT INTO Bilety VALUES (4, '01A', 1920.00, DATE '2026-11-05', 3, 1, 2);

INSERT INTO Pracownicy VALUES (1, 'Marek', 'Zielinski', '80051212345', DATE '1980-05-12', 'ATPL-PL-1001', 4);
INSERT INTO Pracownicy VALUES (2, 'Piotr', 'Wisniewski', '88110354321', DATE '1988-11-03', 'CPL-PL-2045', 1);
INSERT INTO Pracownicy VALUES (3, 'Katarzyna', 'Wojcik', '94021998765', DATE '1994-02-19', 'CC-PL-5512', 2);
INSERT INTO Pracownicy VALUES (4, 'Tomasz', 'Kaminski', '85072511223', DATE '1985-07-25', NULL, 4);

INSERT INTO Stanowiska VALUES (1, 'Kapitan', 28000.00);
INSERT INTO Stanowiska VALUES (2, 'Pierwszy Oficer', 18500.00);
INSERT INTO Stanowiska VALUES (3, 'Steward', 8500.00);
INSERT INTO Stanowiska VALUES (4, 'Inzynier Obslugi', 14000.00);

INSERT INTO Zatrudnienia VALUES (1, 1, DATE '2018-01-01', NULL);
INSERT INTO Zatrudnienia VALUES (2, 2, DATE '2021-06-01', NULL);
INSERT INTO Zatrudnienia VALUES (3, 3, DATE '2023-03-15', NULL);
INSERT INTO Zatrudnienia VALUES (4, 4, DATE '2020-09-01', NULL);

INSERT INTO Obsady_Lotow VALUES (1, 1);
INSERT INTO Obsady_Lotow VALUES (1, 2);
INSERT INTO Obsady_Lotow VALUES (1, 3);
INSERT INTO Obsady_Lotow VALUES (2, 1);
INSERT INTO Obsady_Lotow VALUES (2, 2);
INSERT INTO Obsady_Lotow VALUES (2, 3);
INSERT INTO Obsady_Lotow VALUES (4, 1);
INSERT INTO Obsady_Lotow VALUES (4, 2);
INSERT INTO Obsady_Lotow VALUES (4, 3);

COMMIT;
