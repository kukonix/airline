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