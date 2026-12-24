package de.finanzen.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Buchung;
import de.finanzen.model.Transaktionsart;
import de.finanzen.repository.BuchungRepository;

public class BuchungService
{
    private static final Logger             LOGGER = Logger.getLogger(BuchungService.class.getName());
    private final BuchungRepository         buchungRepository;

    public BuchungService(BuchungRepository buchungRepository)
    {
        this.buchungRepository          = buchungRepository;
    }

    public List<Buchung> getAlle() throws SQLException
    {
        return buchungRepository.getAlle();
    }

    public Buchung getById(long buchung_id) throws SQLException
    {
        if (buchung_id <= 0) throw new ValidationException("Die Buchung-ID muss größer als 0 sein.");
        return buchungRepository.getById(buchung_id);
    }


    public boolean erstelle(Buchung buchung) throws SQLException
    {
        validiere(buchung);
        if (buchung.getId() != 0) throw new ValidationException("Eine neue Buchung darf noch keine ID besitzen.");

        //normalisiere betrag
        BigDecimal normalisierterBetrag = normalisiereBuchungsbetrag(buchung.getBetrag(),buchung.getTransaktion().getTransaktionsart());
        buchung.setBetrag(normalisierterBetrag);

        boolean erfolgreich = buchungRepository.save(buchung);
        if (erfolgreich) LOGGER.log(Level.INFO, "Buchung erstellt: {0}", buchung.getId());
        return erfolgreich;
    }

    public boolean erstelle(Buchung buchung, Connection con) throws SQLException
    {
        validiere(buchung);
        if (buchung.getId() != 0) throw new ValidationException("Eine neue Buchung darf noch keine ID besitzen.");

        //normalisiere betrag
        BigDecimal normalisierterBetrag = normalisiereBuchungsbetrag(buchung.getBetrag(),buchung.getTransaktion().getTransaktionsart());
        buchung.setBetrag(normalisierterBetrag);

        boolean erfolgreich = buchungRepository.save(buchung, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "Buchung erstellt: {0}", buchung.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(Buchung buchung) throws SQLException
    {
        if (buchung.getId() <= 0) throw new ValidationException("Die Buchung besitzt keine gültige ID.");
        validiere(buchung);

        //normalisiere betrag
        BigDecimal normalisierterBetrag = normalisiereBuchungsbetrag(buchung.getBetrag(),buchung.getTransaktion().getTransaktionsart());
        buchung.setBetrag(normalisierterBetrag);

        Buchung vorhanden = buchungRepository.getById(buchung.getId());
        if (vorhanden == null) throw new EntityNotFoundException("Buchung nicht gefunden.");

        boolean erfolgreich = buchungRepository.save(buchung);
        if (erfolgreich) LOGGER.log(Level.INFO, "Buchung aktualisiert: {0}", buchung.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(Buchung buchung, Connection con) throws SQLException
    {
        if (buchung.getId() <= 0) throw new ValidationException("Die Buchung besitzt keine gültige ID.");
        validiere(buchung);

        //normalisiere betrag
        BigDecimal normalisierterBetrag = normalisiereBuchungsbetrag(buchung.getBetrag(),buchung.getTransaktion().getTransaktionsart());
        buchung.setBetrag(normalisierterBetrag);

        Buchung vorhanden = buchungRepository.getById(buchung.getId(), con);
        if (vorhanden == null) throw new EntityNotFoundException("Buchung nicht gefunden.");

        boolean erfolgreich = buchungRepository.save(buchung, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "Buchung aktualisiert: {0}", buchung.getId());
        return erfolgreich;
    }


    public boolean loesche(long buchung_id) throws SQLException
    {
        Buchung buchung = getById(buchung_id);
        if (buchung == null) throw new EntityNotFoundException("Buchung nicht gefunden.");

        boolean erfolgreich = buchungRepository.delete(buchung);
        if (erfolgreich) LOGGER.log(Level.INFO, "Buchung gel\u00f6scht: {0}", buchung_id);
        return erfolgreich;
    }

    public boolean loesche(long buchung_id, Connection con) throws SQLException
    {
        Buchung buchung = buchungRepository.getById(buchung_id, con);
        if (buchung == null) throw new EntityNotFoundException("Buchung nicht gefunden.");

        boolean erfolgreich = buchungRepository.delete(buchung, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "Buchung gel\u00f6scht: {0}", buchung_id);
        return erfolgreich;
    }

    private void validiere(Buchung buchung) throws SQLException
    {
        if (buchung == null)                                                                        throw new ValidationException("Die Buchung darf nicht null sein.");
        if ((buchung.getBetrag() == null) || (buchung.getBetrag().compareTo(BigDecimal.ZERO) == 0)) throw new ValidationException("Der Buchungsbetrag darf nicht leer sein.");

        if (buchung.getKonto() == null)                                                             throw new ValidationException("Das Buchungskonto darf nicht null sein");
        if (buchung.getTransaktion() == null)                                                       throw new ValidationException("Die Transaktion der Buchung darf nicht null sein");
    }

    public List<Buchung> getByTransaktionId(long transaktion_id) throws SQLException
    {
        if (transaktion_id <= 0) throw new ValidationException("Ungültige Transaktions-ID.");
        return buchungRepository.getByTransaktionId(transaktion_id);
    }

    public List<Buchung> getByTransaktionId(long transaktion_id, Connection con) throws SQLException
    {
        if (transaktion_id <= 0) throw new ValidationException("Ungültige Transaktions-ID.");
        return buchungRepository.getByTransaktionId(transaktion_id, con);
    }
    

    public int loescheByTransaktionId(long transaktion_id, Connection con) throws SQLException
    {
        if (transaktion_id <= 0) throw new ValidationException("Ungültige Transaktions-ID.");
        return buchungRepository.deleteByTransaktionId(transaktion_id, con);
    }


    /*
     * Normalisiert den Betrag
     *
     * -Einnahme: absoluter Wert
     * -Ausgabe: absoluter Wert negiert
     * 
     * Der Rest wird durchgelassen.
     */
    private BigDecimal normalisiereBuchungsbetrag(BigDecimal buchungsBetrag, Transaktionsart transaktionsart) throws SQLException
    {
        // Einnahme
        if (transaktionsart.getId() == 1) return buchungsBetrag.abs();

        // Ausgabe
        if (transaktionsart.getId() == 3) return buchungsBetrag.abs().negate();

        // andere Transaktionsarten Vorzeichen beibehalten
        return buchungsBetrag;
    }
}
