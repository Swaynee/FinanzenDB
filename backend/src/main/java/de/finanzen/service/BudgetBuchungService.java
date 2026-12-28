package de.finanzen.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.database.DatabaseConnection;
import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Budget;
import de.finanzen.model.BudgetBuchung;
import de.finanzen.repository.BudgetBuchungRepository;
import de.finanzen.repository.BudgetRepository;

public class BudgetBuchungService
{
    private static final Logger           LOGGER = Logger.getLogger(BudgetBuchungService.class.getName());
    private final BudgetBuchungRepository budgetBuchungRepository;
    private final BudgetRepository        budgetRepository;

    public BudgetBuchungService(BudgetBuchungRepository budgetBuchungRepository, BudgetRepository budgetRepository)
    {
        this.budgetBuchungRepository = budgetBuchungRepository;
        this.budgetRepository        = budgetRepository;
    }

    public List<BudgetBuchung> getAlle() throws SQLException
    {
        return budgetBuchungRepository.getAlle();
    }

    public BudgetBuchung getById(long budgetBuchung_id) throws SQLException
    {
        if (budgetBuchung_id <= 0) throw new ValidationException("Die BudgetBuchung-ID muss größer als 0 sein.");
        return budgetBuchungRepository.getById(budgetBuchung_id);
    }

    public boolean erstelle(BudgetBuchung budgetBuchung) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return erstelle(budgetBuchung, con);
        }
    }

    public boolean erstelle(BudgetBuchung budgetBuchung, Connection con) throws SQLException
    {
        validiere(budgetBuchung);
        if (budgetBuchung.getId() != 0) throw new ValidationException("Eine neue BudgetBuchung darf noch keine ID besitzen.");
        validiereBudget(budgetBuchung, true, con);

        //normalisiere betrag
        BigDecimal normalisierterBetrag = FinanzenService.normalisiereBuchungsbetrag(budgetBuchung.getBetrag(), budgetBuchung.getTransaktion().getTransaktionsart());
        budgetBuchung.setBetrag(normalisierterBetrag);

        boolean erfolgreich = budgetBuchungRepository.save(budgetBuchung, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "BudgetBuchung erstellt: {0}", budgetBuchung.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(BudgetBuchung budgetBuchung) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return aktualisiere(budgetBuchung, con);
        }
    }

    public boolean aktualisiere(BudgetBuchung budgetBuchung, Connection con) throws SQLException
    {
        validiere(budgetBuchung);
        if (budgetBuchung.getId() <= 0) throw new ValidationException("Die BudgetBuchung besitzt keine gültige ID.");

        //normalisiere betrag
        BigDecimal normalisierterBetrag = FinanzenService.normalisiereBuchungsbetrag(budgetBuchung.getBetrag(), budgetBuchung.getTransaktion().getTransaktionsart());
        budgetBuchung.setBetrag(normalisierterBetrag);

        BudgetBuchung vorhanden = budgetBuchungRepository.getById(budgetBuchung.getId(), con);
        if (vorhanden == null) throw new EntityNotFoundException("BudgetBuchung nicht gefunden.");

        boolean budgetGeaendert = vorhanden.getBudget().getId() != budgetBuchung.getBudget().getId();
        if (budgetGeaendert) validiereBudget(budgetBuchung, true, con);

        boolean erfolgreich = budgetBuchungRepository.save(budgetBuchung, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "BudgetBuchung aktualisiert: {0}", budgetBuchung.getId());
        return erfolgreich;
    }

    public boolean loesche(long budgetBuchung_id) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return loesche(budgetBuchung_id, con);
        }
    }

    public boolean loesche(long budgetBuchung_id, Connection con) throws SQLException
    {
        BudgetBuchung budgetBuchung = budgetBuchungRepository.getById(budgetBuchung_id, con);
        if (budgetBuchung == null) throw new EntityNotFoundException("BudgetBuchung nicht gefunden.");

        boolean erfolgreich = budgetBuchungRepository.delete(budgetBuchung, con);
        if (erfolgreich) LOGGER.log(Level.INFO, "BudgetBuchung gel\u00f6scht: {0}", budgetBuchung_id);
        return erfolgreich;
    }

    public List<BudgetBuchung> getByTransaktionId(long transaktion_id) throws SQLException
    {
        if (transaktion_id <= 0) throw new ValidationException("Ungültige Transaktions-ID.");
        return budgetBuchungRepository.getByTransaktionId(transaktion_id);
    }

    public List<BudgetBuchung> getByTransaktionId(long transaktion_id, Connection con) throws SQLException
    {
        if (transaktion_id <= 0) throw new ValidationException("Ungültige Transaktions-ID.");
        return budgetBuchungRepository.getByTransaktionId(transaktion_id, con);
    }

    private void validiere(BudgetBuchung budgetBuchung) throws SQLException
    {
        if (budgetBuchung == null) throw new ValidationException("Die BudgetBuchung darf nicht null sein.");
        if ((budgetBuchung.getBetrag() == null) || (budgetBuchung.getBetrag().compareTo(BigDecimal.ZERO) == 0)) throw new ValidationException("Der BudgetBuchungsbetrag darf nicht leer oder 0 sein.");

        if (budgetBuchung.getBudget() == null) throw new ValidationException("Das BudgetBuchungsbudget darf nicht null sein");
        if (budgetBuchung.getBudget().getId() <= 0) throw new ValidationException("Ungültige Budget-ID.");

        if (budgetBuchung.getTransaktion() == null) throw new ValidationException("Die Transaktion der BudgetBuchung darf nicht null sein");
        if (budgetBuchung.getTransaktion().getId() <= 0) throw new ValidationException("Ungültige Transaktions-ID.");

        if (budgetBuchung.getTransaktion().getTransaktionsart() == null) throw new ValidationException("Die Transaktion benötigt eine Transaktionsart.");
    }

    private void validiereBudget(BudgetBuchung budgetBuchung, boolean mussAktivSein, Connection con) throws SQLException
    {
        Budget budget = budgetRepository.getById(budgetBuchung.getBudget().getId(), con);
        if (budget == null) throw new ValidationException("Das Buchungsbudget existiert nicht.");
        if (mussAktivSein && !budget.istAktiv()) throw new ValidationException("Das Buchungsbudget ist deaktiviert.");
    }
}
