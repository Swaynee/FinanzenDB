package de.finanzen.service;

import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.finanzen.model.Transaktion;
import de.finanzen.model.Transaktionsart;
import de.finanzen.repository.TransaktionRepository;
import de.finanzen.repository.TransaktionsartRepository;

public class TransaktionServiceTest
{
    private TransaktionRepository     transaktionRepository;
    private TransaktionsartRepository transaktionsartRepository;
    private TransaktionService        transaktionService;

    @BeforeEach
    void setUp()
    {
        transaktionRepository     = mock(TransaktionRepository.class);
        transaktionsartRepository = mock(TransaktionsartRepository.class);
        transaktionService        = new TransaktionService(transaktionRepository, transaktionsartRepository);
    }

    @Test
    void testGetByIdUngueltigeId()
    {
        assertThrows(IllegalArgumentException.class, () ->
        {
            transaktionService.getById(0);
        });

        assertThrows(IllegalArgumentException.class, () ->
        {
            transaktionService.getById(-1);
        });
    }

    @Test
    void testErstelleNull()
    {
        assertThrows(IllegalArgumentException.class, () ->
        {
            transaktionService.erstelle(null);
        });
    }

    @Test
    void testAktualisiereNull()
    {
        assertThrows(IllegalArgumentException.class, () ->
        {
            transaktionService.aktualisiere(null);
        });
    }

    @Test
    void testErstelleErfolgreich() throws SQLException
    {
        // Transaktionsart erstellen
        Transaktionsart art = new Transaktionsart();
        art.setId(1);
        art.setName("Einnahme");

        // Transaktion erstellen
        Transaktion transaktion = new Transaktion();
        transaktion.setTransaktionsart(art);
        transaktion.setDatum(LocalDate.of(2026, 11, 12));
        transaktion.setPlanungsmonat(LocalDate.of(2026, 11, 1));
        transaktion.setBeschreibung("Testtransaktion");

        // Repository-Verhalten simulieren
        when(transaktionRepository.save(transaktion)).thenReturn(true);

        // Service-Methode aufrufen
        boolean erfolgreich = transaktionService.erstelle(transaktion);

        // Ergebnis überprüfen
        assertTrue(erfolgreich);
        verify(transaktionRepository).save(transaktion);
    }
}