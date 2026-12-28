package de.finanzen.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.database.DatabaseConnection;
import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Transaktion;
import de.finanzen.model.Transaktionsart;
import de.finanzen.repository.TransaktionRepository;
import de.finanzen.repository.TransaktionsartRepository;

public class TransaktionService
{
    private static final Logger             LOGGER = Logger.getLogger(TransaktionService.class.getName());
    private final TransaktionRepository     transaktionRepository;
    private final TransaktionsartRepository transaktionsartRepository;

    public TransaktionService(TransaktionRepository transaktionRepository, TransaktionsartRepository transaktionsartRepository)
    {
        this.transaktionRepository     = transaktionRepository;
        this.transaktionsartRepository = transaktionsartRepository;
    }

    public List<Transaktion> getAlle() throws SQLException
    {
        return transaktionRepository.getAlle();
    }

    public Transaktion getById(long transaktion_id) throws SQLException
    {
        if (transaktion_id <= 0) throw new ValidationException("Die Transaktion-ID muss größer als 0 sein.");
        return transaktionRepository.getById(transaktion_id);
    }

    public boolean erstelle(Transaktion transaktion) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return erstelle(transaktion, con);
        }
    }

    public boolean erstelle(Transaktion transaktion, Connection con) throws SQLException
    {
        validiere(transaktion);
        validiereTransaktionsart(transaktion, con);

        if (transaktion.getId() != 0) throw new ValidationException("Eine neue Transaktion darf noch keine ID besitzen.");

        boolean erfolgreich = transaktionRepository.save(transaktion, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "Transaktion erstellt: {0}", transaktion.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(Transaktion transaktion) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return aktualisiere(transaktion, con);
        }
    }

    public boolean aktualisiere(Transaktion transaktion, Connection con) throws SQLException
    {
        validiere(transaktion);
        validiereTransaktionsart(transaktion, con);

        if (transaktion.getId() <= 0) throw new ValidationException("Die Transaktion besitzt keine gültige ID.");

        Transaktion vorhanden = transaktionRepository.getById(transaktion.getId(), con);
        if (vorhanden == null) throw new EntityNotFoundException("Die Transaktion wurde nicht gefunden.");

        boolean erfolgreich = transaktionRepository.save(transaktion, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "Transaktion aktualisiert: {0}", transaktion.getId());
        return erfolgreich;
    }

    /*
     * Löscht eine Transaktion aus der Datenbank.
     * Zugehörige Buchungen und Budgetbuchungen werden
     * durch ON DELETE CASCADE automatisch mitgelöscht.
     */
    public boolean loesche(long transaktion_id) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return loesche(transaktion_id, con);
        }
    }

    public boolean loesche(long transaktion_id, Connection con) throws SQLException
    {
        Transaktion transaktion = transaktionRepository.getById(transaktion_id, con);
        if (transaktion == null) throw new EntityNotFoundException("Die Transaktion wurde nicht gefunden.");

        boolean erfolgreich = transaktionRepository.delete(transaktion, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "Transaktion gel\u00f6scht: {0}", transaktion_id);
        return erfolgreich;
    }

    private void validiere(Transaktion transaktion) throws SQLException
    {
        if (transaktion == null) throw new ValidationException("Die Transaktion darf nicht null sein.");
        if (transaktion.getDatum() == null) throw new ValidationException("Das Transaktionsdatum darf nicht leer sein.");
        if (transaktion.getPlanungsmonat() == null) throw new ValidationException("Der Transaktionsplanungsmonat darf nicht leer sein.");
        if (transaktion.getBeschreibung() == null || transaktion.getBeschreibung().trim().isEmpty()) throw new ValidationException("Der Transaktionsbeschreibung darf nicht leer sein.");

        if (transaktion.getTransaktionsart() == null) throw new ValidationException("Die Transaktion benötigt eine Transaktionsart.");
        if (transaktion.getTransaktionsart().getId() <= 0) throw new ValidationException("Ungültige Transaktionsart-ID.");

        if (transaktion.getBeschreibung().length() > 255) throw new ValidationException("Die Beschreibung darf maximal 255 Zeichen besitzen.");

        // nur der monat ist relevant, daher tag immer auf 1 normalisieren
        transaktion.setPlanungsmonat(transaktion.getPlanungsmonat().withDayOfMonth(1));
    }

    public boolean wiederkehrendeTransaktionExistiertBereits(int transaktion_wiederkehrend_id, LocalDate planungsmonat) throws SQLException
    {
        return transaktionRepository.wiederkehrendeTransaktionExistiertBereits(transaktion_wiederkehrend_id, planungsmonat);
    }

    public void validiereTransaktionsart(Transaktion transaktion, Connection con) throws SQLException
    {
        Transaktionsart transaktionsart = transaktionsartRepository.getById(transaktion.getTransaktionsart().getId(), con);
        if (transaktionsart == null) throw new ValidationException("Die Transaktionsart existiert nicht.");
        transaktion.setTransaktionsart(transaktionsart);
    }

}
