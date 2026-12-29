CREATE TABLE IF NOT EXISTS Kraje (
                       ID_kraju INTEGER NOT NULL,
                       Nazwa VARCHAR2(60) NOT NULL,
                       Kod_ISO CHAR(2) NOT NULL,
                       CONSTRAINT PK_Kraje PRIMARY KEY (ID_kraju),
                       CONSTRAINT UQ_Kraje_Nazwa UNIQUE (Nazwa),
                       CONSTRAINT UQ_Kraje_ISO UNIQUE (Kod_ISO)
);

CREATE TABLE IF NOT EXISTS Poczty (
                        ID_poczty INTEGER NOT NULL,
                        Kod_pocztowy VARCHAR2(10) NOT NULL,
                        Poczta VARCHAR2(60) NOT NULL,
                        CONSTRAINT PK_Poczty PRIMARY KEY (ID_poczty),
                        CONSTRAINT UQ_Poczty_Kod UNIQUE (Kod_pocztowy)
);

CREATE TABLE IF NOT EXISTS Adresy (
                        ID_adresu INTEGER NOT NULL,
                        Ulica VARCHAR2(60) NOT NULL,
                        Numer_domu VARCHAR2(10) NOT NULL,
                        Numer_mieszkania VARCHAR2(10),
                        Miasto VARCHAR2(50) NOT NULL,
                        ID_poczty INTEGER NOT NULL,
                        ID_kraju INTEGER NOT NULL,
                        CONSTRAINT PK_Adresy PRIMARY KEY (ID_adresu),
                        CONSTRAINT FK_Adresy_Poczty FOREIGN KEY (ID_poczty) REFERENCES Poczty (ID_poczty),
                        CONSTRAINT FK_Adresy_Kraje FOREIGN KEY (ID_kraju) REFERENCES Kraje (ID_kraju)
);

CREATE TABLE IF NOT EXISTS Lotniska (
                          ID_lotniska INTEGER NOT NULL,
                          Kod_IATA CHAR(3) NOT NULL,
                          Kod_ICAO CHAR(4) NOT NULL,
                          Nazwa VARCHAR2(100) NOT NULL,
                          Miasto VARCHAR2(50) NOT NULL,
                          Strefa_czasowa VARCHAR2(10) NOT NULL,
                          Czy_baza CHAR(1) NOT NULL,
                          ID_kraju INTEGER NOT NULL,
                          CONSTRAINT PK_Lotniska PRIMARY KEY (ID_lotniska),
                          CONSTRAINT UQ_Lotniska_IATA UNIQUE (Kod_IATA),
                          CONSTRAINT UQ_Lotniska_ICAO UNIQUE (Kod_ICAO),
                          CONSTRAINT CHK_Lotniska_Baza CHECK (Czy_baza IN ('T', 'N')),
                          CONSTRAINT FK_Lotniska_Kraje FOREIGN KEY (ID_kraju) REFERENCES Kraje (ID_kraju)
);

CREATE TABLE IF NOT EXISTS Trasy (
                       ID_trasy INTEGER NOT NULL,
                       Kod_trasy VARCHAR2(10) NOT NULL,
                       Dystans_km INTEGER NOT NULL,
                       Standardowy_czas_lotu INTEGER NOT NULL,
                       Czy_aktywna CHAR(1) NOT NULL,
                       ID_lotniska_odlotu INTEGER NOT NULL,
                       ID_lotniska_przylotu INTEGER NOT NULL,
                       CONSTRAINT PK_Trasy PRIMARY KEY (ID_trasy),
                       CONSTRAINT UQ_Trasy_Kod UNIQUE (Kod_trasy),
                       CONSTRAINT CHK_Trasy_Dystans CHECK (Dystans_km > 0),
                       CONSTRAINT CHK_Trasy_Czas CHECK (Standardowy_czas_lotu > 0),
                       CONSTRAINT CHK_Trasy_Aktywna CHECK (Czy_aktywna IN ('T', 'N')),
                       CONSTRAINT CHK_Trasy_Lotniska CHECK (ID_lotniska_odlotu <> ID_lotniska_przylotu),
                       CONSTRAINT FK_Trasy_Odlot FOREIGN KEY (ID_lotniska_odlotu) REFERENCES Lotniska (ID_lotniska),
                       CONSTRAINT FK_Trasy_Przylot FOREIGN KEY (ID_lotniska_przylotu) REFERENCES Lotniska (ID_lotniska)
);

CREATE TABLE IF NOT EXISTS Typy_Samolotow (
                                ID_typu INTEGER NOT NULL,
                                Producent VARCHAR2(40) NOT NULL,
                                Model VARCHAR2(40) NOT NULL,
                                Predkosc_przelotowa INTEGER NOT NULL,
                                Zasieg_km INTEGER NOT NULL,
                                Wymagana_zaloga INTEGER NOT NULL,
                                CONSTRAINT PK_Typy_Samolotow PRIMARY KEY (ID_typu),
                                CONSTRAINT CHK_Typy_Predkosc CHECK (Predkosc_przelotowa > 0),
                                CONSTRAINT CHK_Typy_Zasieg CHECK (Zasieg_km > 0),
                                CONSTRAINT CHK_Typy_Zaloga CHECK (Wymagana_zaloga > 0)
);

CREATE TABLE IF NOT EXISTS Klasy_Podrozy (
                               ID_klasy INTEGER NOT NULL,
                               Nazwa VARCHAR2(30) NOT NULL,
                               Maksymalny_bagaz_kg INTEGER NOT NULL,
                               Czy_posilek_w_cenie CHAR(1) NOT NULL,
                               CONSTRAINT PK_Klasy_Podrozy PRIMARY KEY (ID_klasy),
                               CONSTRAINT UQ_Klasy_Nazwa UNIQUE (Nazwa),
                               CONSTRAINT CHK_Klasy_Bagaz CHECK (Maksymalny_bagaz_kg >= 0),
                               CONSTRAINT CHK_Klasy_Posilek CHECK (Czy_posilek_w_cenie IN ('T', 'N'))
);

CREATE TABLE IF NOT EXISTS Cennik (
                               ID_cennika INTEGER NOT NULL,
                               Stawka_bazowa NUMBER(10, 2) NOT NULL,
                               Stawka_za_km NUMBER(10, 4) NOT NULL,
                               Mnoznik_business NUMBER(6, 2) NOT NULL,
                               CONSTRAINT PK_Cennik PRIMARY KEY (ID_cennika),
                               CONSTRAINT CHK_Cennik_Bazowa CHECK (Stawka_bazowa >= 0),
                               CONSTRAINT CHK_Cennik_Km CHECK (Stawka_za_km >= 0),
                               CONSTRAINT CHK_Cennik_Mnoznik CHECK (Mnoznik_business >= 1)
);

CREATE TABLE IF NOT EXISTS Konfiguracje_Miejsc (
                                     ID_typu INTEGER NOT NULL,
                                     ID_klasy INTEGER NOT NULL,
                                     Liczba_miejsc INTEGER NOT NULL,
                                     CONSTRAINT PK_Konfiguracje_Miejsc PRIMARY KEY (ID_typu, ID_klasy),
                                     CONSTRAINT CHK_Konfig_Miejsca CHECK (Liczba_miejsc > 0),
                                     CONSTRAINT FK_Konfig_Typy FOREIGN KEY (ID_typu) REFERENCES Typy_Samolotow (ID_typu),
                                     CONSTRAINT FK_Konfig_Klasy FOREIGN KEY (ID_klasy) REFERENCES Klasy_Podrozy (ID_klasy)
);

CREATE TABLE IF NOT EXISTS Samoloty (
                          ID_samolotu INTEGER NOT NULL,
                          Numer_rejestracyjny VARCHAR2(10) NOT NULL,
                          Numer_seryjny VARCHAR2(30) NOT NULL,
                          Data_produkcji DATE NOT NULL,
                          Data_zakupu DATE NOT NULL,
                          Wylatane_godziny FLOAT(53) NOT NULL,
                          Status_techniczny CHAR(1) NOT NULL,
                          ID_typu INTEGER NOT NULL,
                          CONSTRAINT PK_Samoloty PRIMARY KEY (ID_samolotu),
                          CONSTRAINT UQ_Samoloty_Rej UNIQUE (Numer_rejestracyjny),
                          CONSTRAINT UQ_Samoloty_Ser UNIQUE (Numer_seryjny),
                          CONSTRAINT CHK_Samoloty_Godz CHECK (Wylatane_godziny >= 0),
                          CONSTRAINT CHK_Samoloty_Daty CHECK (Data_zakupu >= Data_produkcji),
                          CONSTRAINT CHK_Samoloty_Status CHECK (Status_techniczny IN ('A', 'S', 'W')),
                          CONSTRAINT FK_Samoloty_Typy FOREIGN KEY (ID_typu) REFERENCES Typy_Samolotow (ID_typu)
);

CREATE TABLE IF NOT EXISTS Typy_Przegladow (
                                 ID_typu_przegladu INTEGER NOT NULL,
                                 Kod CHAR(1) NOT NULL,
                                 Nazwa VARCHAR2(50) NOT NULL,
                                 Opis VARCHAR2(250),
                                 CONSTRAINT PK_Typy_Przegladow PRIMARY KEY (ID_typu_przegladu),
                                 CONSTRAINT UQ_Typy_Przegl_Kod UNIQUE (Kod),
                                 CONSTRAINT CHK_Typy_Przegl_Kod CHECK (Kod IN ('A', 'B', 'C', 'D'))
);

CREATE TABLE IF NOT EXISTS Przeglady_Techniczne (
                                      ID_przegladu INTEGER NOT NULL,
                                      Data_rozpoczecia DATE NOT NULL,
                                      Data_zakonczenia DATE,
                                      Koszt NUMBER(10, 2) NOT NULL,
                                      Wynik_inspekcji VARCHAR2(20),
                                      Opis_usterek CLOB,
                                      ID_samolotu INTEGER NOT NULL,
                                      ID_typu_przegladu INTEGER NOT NULL,
                                      CONSTRAINT PK_Przeglady_Tech PRIMARY KEY (ID_przegladu),
                                      CONSTRAINT CHK_Przeglady_Daty CHECK (Data_zakonczenia IS NULL OR Data_zakonczenia >= Data_rozpoczecia),
                                      CONSTRAINT CHK_Przeglady_Koszt CHECK (Koszt >= 0),
                                      CONSTRAINT FK_Przeglady_Samoloty FOREIGN KEY (ID_samolotu) REFERENCES Samoloty (ID_samolotu),
                                      CONSTRAINT FK_Przeglady_Typy FOREIGN KEY (ID_typu_przegladu) REFERENCES Typy_Przegladow (ID_typu_przegladu)
);

CREATE TABLE IF NOT EXISTS Loty (
                      ID_lotu INTEGER NOT NULL,
                      Numer_lotu VARCHAR2(10) NOT NULL,
                      Planowany_odlot TIMESTAMP NOT NULL,
                      Planowany_przylot TIMESTAMP NOT NULL,
                      Rzeczywisty_odlot TIMESTAMP,
                      Rzeczywisty_przylot TIMESTAMP,
                      Status_lotu CHAR(1) NOT NULL,
                      Bramka VARCHAR2(5),
                      ID_trasy INTEGER NOT NULL,
                      ID_samolotu INTEGER NOT NULL,
                      CONSTRAINT PK_Loty PRIMARY KEY (ID_lotu),
                      CONSTRAINT CHK_Loty_Plan CHECK (Planowany_przylot > Planowany_odlot),
                      CONSTRAINT CHK_Loty_Rzecz CHECK (Rzeczywisty_przylot IS NULL OR Rzeczywisty_odlot IS NULL OR Rzeczywisty_przylot > Rzeczywisty_odlot),
                      CONSTRAINT CHK_Loty_Status CHECK (Status_lotu IN ('P', 'T', 'L', 'S', 'O')),
                      CONSTRAINT FK_Loty_Trasy FOREIGN KEY (ID_trasy) REFERENCES Trasy (ID_trasy),
                      CONSTRAINT FK_Loty_Samoloty FOREIGN KEY (ID_samolotu) REFERENCES Samoloty (ID_samolotu)
);

CREATE TABLE IF NOT EXISTS Pasazerowie (
                             ID_pasazera INTEGER NOT NULL,
                             Imie VARCHAR2(30) NOT NULL,
                             Nazwisko VARCHAR2(40) NOT NULL,
                             Numer_dokumentu VARCHAR2(20) NOT NULL,
                             Data_urodzenia DATE NOT NULL,
                             Email VARCHAR2(60) NOT NULL,
                             Nr_telefonu CHAR(15),
                             Haslo VARCHAR2(100),
                             ID_adresu INTEGER NOT NULL,
                             CONSTRAINT PK_Pasazerowie PRIMARY KEY (ID_pasazera),
                             CONSTRAINT UQ_Pasazerowie_Dok UNIQUE (Numer_dokumentu),
                             CONSTRAINT UQ_Pasazerowie_Email UNIQUE (Email),
                             CONSTRAINT FK_Pasazerowie_Adresy FOREIGN KEY (ID_adresu) REFERENCES Adresy (ID_adresu)
);

CREATE TABLE IF NOT EXISTS Bilety (
                        ID_biletu INTEGER NOT NULL,
                        Nr_miejsca VARCHAR2(5) NOT NULL,
                        Cena NUMBER(10, 2) NOT NULL,
                        Data_zakupu DATE NOT NULL,
                        ID_lotu INTEGER NOT NULL,
                        ID_pasazera INTEGER NOT NULL,
                        ID_klasy INTEGER NOT NULL,
                        CONSTRAINT PK_Bilety PRIMARY KEY (ID_biletu),
                        CONSTRAINT UQ_Bilety_Lot_Miejsce UNIQUE (ID_lotu, Nr_miejsca),
                        CONSTRAINT CHK_Bilety_Cena CHECK (Cena > 0),
                        CONSTRAINT FK_Bilety_Loty FOREIGN KEY (ID_lotu) REFERENCES Loty (ID_lotu),
                        CONSTRAINT FK_Bilety_Pasazerowie FOREIGN KEY (ID_pasazera) REFERENCES Pasazerowie (ID_pasazera),
                        CONSTRAINT FK_Bilety_Klasy FOREIGN KEY (ID_klasy) REFERENCES Klasy_Podrozy (ID_klasy)
);

CREATE TABLE IF NOT EXISTS Pracownicy (
                            ID_pracownika INTEGER NOT NULL,
                            Imie VARCHAR2(30) NOT NULL,
                            Nazwisko VARCHAR2(40) NOT NULL,
                            PESEL CHAR(11),
                            Data_urodzenia DATE NOT NULL,
                            Nr_licencji_lotniczej VARCHAR2(30),
                            ID_adresu INTEGER NOT NULL,
                            CONSTRAINT PK_Pracownicy PRIMARY KEY (ID_pracownika),
                            CONSTRAINT UQ_Pracownicy_PESEL UNIQUE (PESEL),
                            CONSTRAINT FK_Pracownicy_Adresy FOREIGN KEY (ID_adresu) REFERENCES Adresy (ID_adresu)
);

CREATE TABLE IF NOT EXISTS Stanowiska (
                            ID_stanowiska INTEGER NOT NULL,
                            Nazwa VARCHAR2(30) NOT NULL,
                            Wynagrodzenie NUMBER(10, 2) NOT NULL,
                            CONSTRAINT PK_Stanowiska PRIMARY KEY (ID_stanowiska),
                            CONSTRAINT UQ_Stanowiska_Nazwa UNIQUE (Nazwa),
                            CONSTRAINT CHK_Stanowiska_Wynag CHECK (Wynagrodzenie > 0)
);

CREATE TABLE IF NOT EXISTS Zatrudnienia (
                              ID_pracownika INTEGER NOT NULL,
                              ID_stanowiska INTEGER NOT NULL,
                              Data_od DATE NOT NULL,
                              Data_do DATE,
                              CONSTRAINT PK_Zatrudnienia PRIMARY KEY (ID_pracownika, ID_stanowiska, Data_od),
                              CONSTRAINT CHK_Zatrudnienia_Daty CHECK (Data_do IS NULL OR Data_do >= Data_od),
                              CONSTRAINT FK_Zatrudnienia_Prac FOREIGN KEY (ID_pracownika) REFERENCES Pracownicy (ID_pracownika),
                              CONSTRAINT FK_Zatrudnienia_Stan FOREIGN KEY (ID_stanowiska) REFERENCES Stanowiska (ID_stanowiska)
);

CREATE TABLE IF NOT EXISTS Obsady_Lotow (
                              ID_lotu INTEGER NOT NULL,
                              ID_pracownika INTEGER NOT NULL,
                              CONSTRAINT PK_Obsady_Lotow PRIMARY KEY (ID_lotu, ID_pracownika),
                              CONSTRAINT FK_Obsady_Loty FOREIGN KEY (ID_lotu) REFERENCES Loty (ID_lotu),
                              CONSTRAINT FK_Obsady_Pracownicy FOREIGN KEY (ID_pracownika) REFERENCES Pracownicy (ID_pracownika)
);

-- Sekwencje dla aplikacji webowej (startują od 100, żeby nie kolidować z danymi testowymi)
CREATE SEQUENCE IF NOT EXISTS SEQ_ADRESY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_LOTY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_SAMOLOTY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_PASAZEROWIE START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_BILETY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_PRZEGLADY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_LOTNISKA START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_TRASY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_TYPY_SAMOLOTOW START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_PRACOWNICY START WITH 100 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS SEQ_POCZTY START WITH 100 INCREMENT BY 1;