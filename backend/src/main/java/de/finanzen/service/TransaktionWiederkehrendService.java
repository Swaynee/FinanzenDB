
package de.finanzen.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Budget;
import de.finanzen.model.Konto;
import de.finanzen.model.TransaktionWiederkehrend;
import de.finanzen.repository.BudgetRepository;
import de.finanzen.repository.KontoRepository;
import de.finanzen.repository.TransaktionWiederkehrendRepository;
import de.finanzen.repository.TransaktionsartRepository;

public class TransaktionWiederkehrendService
{
    private static final Logger                      LOGGER = Logger.getLogger(TransaktionWiederkehrendService.class.getName());
    private final TransaktionWiederkehrendRepository transaktionWiederkehrendRepository;
    private final TransaktionsartRepository          transaktionsartRepository;
    private final KontoRepository                    kontoRepository;
    private final BudgetRepository                   budgetRepository;

    public TransaktionWiederkehrendService(TransaktionWiederkehrendRepository transaktionWiederkehrendRepository, TransaktionsartRepository transaktionsartRepository, KontoRepository kontoRepository, BudgetRepository budgetRepository)
    {
        this.transaktionWiederkehrendRepository = transaktionWiederkehrendRepository;
        this.transaktionsartRepository          = transaktionsartRepository;
        this.kontoRepository                    = kontoRepository;
        this.budgetRepository                   = budgetRepository;
    }

    public List<TransaktionWiederkehrend> getAlleGueltige() throws SQLException
    {
        return transaktionWiederkehrendRepository.getAlleGueltige();
    }

    public List<TransaktionWiederkehrend> getAlleGueltige(LocalDate monatsanfang, LocalDate monatsende) throws SQLException
    {
        return transaktionWiederkehrendRepository.getAlleGueltige(monatsanfang, monatsende);
    }

    public TransaktionWiederkehrend getById(int transaktionWiederkehrend_id) throws SQLException
    {
        if (transaktionWiederkehrend_id <= 0) throw new ValidationException("Die TransaktionWiederkehrend-ID muss größer als 0 sein.");
        return transaktionWiederkehrendRepository.getById(transaktionWiederkehrend_id);
    }

    public boolean erstelle(TransaktionWiederkehrend transaktionWiederkehrend) throws SQLException
    {
        validiere(transaktionWiederkehrend);

        transaktionWiederkehrend.setBetrag(transaktionWiederkehrend.getBetrag().abs());

        if (transaktionWiederkehrend.getId() != 0) throw new ValidationException("Eine neue TransaktionWiederkehrend darf noch keine ID besitzen.");

        boolean erfolgreich = transaktionWiederkehrendRepository.save(transaktionWiederkehrend);
        if (erfolgreich) LOGGER.log(Level.INFO, "TransaktionWiederkehrend erstellt: {0}", transaktionWiederkehrend.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(TransaktionWiederkehrend transaktionWiederkehrend) throws SQLException
    {
        validiere(transaktionWiederkehrend);

        transaktionWiederkehrend.setBetrag(transaktionWiederkehrend.getBetrag().abs());

        if (transaktionWiederkehrend.getId() <= 0) throw new ValidationException("Die TransaktionWiederkehrend besitzt keine gültige ID.");

        TransaktionWiederkehrend vorhanden = transaktionWiederkehrendRepository.getById(transaktionWiederkehrend.getId());
        if (vorhanden == null) throw new EntityNotFoundException("Die TransaktionWiederkehrend wurde nicht gefunden.");

        boolean erfolgreich = transaktionWiederkehrendRepository.save(transaktionWiederkehrend);
        if (erfolgreich) LOGGER.log(Level.INFO, "TransaktionWiederkehrend aktualisiert: {0}", transaktionWiederkehrend.getId());
        return erfolgreich;
    }

    private void validiere(TransaktionWiederkehrend tw) throws SQLException
    {
        if (tw == null) throw new ValidationException("Die TransaktionWiederkehrend darf nicht null sein.");
        if (tw.getBeschreibung() == null || tw.getBeschreibung().isBlank()) throw new ValidationException("Der TransaktionWiederkehrendsbeschreibung darf nicht leer sein.");
        if ((tw.getBetrag() == null) || (tw.getBetrag().compareTo(BigDecimal.ZERO) == 0)) throw new ValidationException("Der TransaktionWiederkehrendsbetrag darf nicht leer oder 0 sein.");

        if ((tw.getZahlungstag() < 1) || (tw.getZahlungstag() > 31)) throw new ValidationException("Der TransaktionWiederkehrendzahlungstag muss zwischen 1 und 31 liegen");
        if (tw.getGueltigAb() == null) throw new ValidationException("Das TransaktionWiederkehrend Gueltig ab Datum darf nicht leer sein.");
        if ((tw.getGueltigBis() != null) && (tw.getGueltigBis().isBefore(tw.getGueltigAb()))) throw new ValidationException("Das TransaktionWiederkehrend Gueltig bis Datum darf nicht kleiner als das Gültig ab Datum sein.");

        if (tw.getTransaktionsart() == null) throw new ValidationException("Die TransaktionWiederkehrend benötigt eine Transaktionsart.");

        if (tw.getKonto() != null && tw.getKonto().getId() <= 0) throw new ValidationException("Ungültige Konto-ID.");
        if (tw.getKontoZiel() != null && tw.getKontoZiel().getId() <= 0) throw new ValidationException("Ungültige Zielkonto-ID.");

        if (tw.getKonto() != null && tw.getKontoZiel() != null && tw.getKonto().getId() == tw.getKontoZiel().getId()) throw new ValidationException("Quellkonto und Zielkonto dürfen nicht identisch sein.");

        if (tw.getBudget() != null && tw.getBudget().getId() <= 0) throw new ValidationException("Ungültige Budget-ID.");
        if (tw.getBudgetZiel() != null && tw.getBudgetZiel().getId() <= 0) throw new ValidationException("Ungültige Zielbudget-ID.");
        if (tw.getBudget() != null && tw.getBudgetZiel() != null && tw.getBudget().getId() == tw.getBudgetZiel().getId()) throw new ValidationException("Quellbudget und Zielbudget dürfen nicht identisch sein.");

        if (tw.getBeschreibung().length() > 255) throw new ValidationException("Die Beschreibung darf maximal 255 Zeichen besitzen.");
        if (tw.getPlanungsmonatVersatz() < -31 || tw.getPlanungsmonatVersatz() > 31) throw new ValidationException("Der Planungsmonatversatz muss zwischen -31 und 31 liegen.");

        if (transaktionsartRepository.getById(tw.getTransaktionsart().getId()) == null) throw new ValidationException("Die Transaktionsart existiert nicht.");
        validiereTransaktionsart(tw);

        validiereKonto(tw.getKonto());
        validiereKonto(tw.getKontoZiel());

        validiereBudget(tw.getBudget());
        validiereBudget(tw.getBudgetZiel());
    }

    private void validiereKonto(Konto konto) throws SQLException
    {
        if (konto == null) return;
        Konto vorhanden = kontoRepository.getById(konto.getId());
        if (vorhanden == null) throw new ValidationException("Das Konto existiert nicht.");
        if (!vorhanden.istAktiv()) throw new ValidationException("Das Konto ist deaktiviert.");
    }

    private void validiereBudget(Budget budget) throws SQLException
    {
        if (budget == null) return;
        Budget vorhanden = budgetRepository.getById(budget.getId());
        if (vorhanden == null) throw new ValidationException("Das Budget existiert nicht.");
        if (!vorhanden.istAktiv()) throw new ValidationException("Das Budget ist deaktiviert.");
    }

    private void validiereTransaktionsart(TransaktionWiederkehrend tw)
    {
        switch (tw.getTransaktionsart().getId())
        {
            case 1, 3 ->
            {
                if (tw.getKonto() == null) throw new ValidationException("Einnahmen und Ausgaben benötigen ein Konto.");
                if (tw.getKontoZiel() != null || tw.getBudgetZiel() != null) throw new ValidationException("Einnahmen und Ausgaben dürfen keine Zielkonten oder Zielbudgets enthalten.");
            }
            case 2 ->
            {
                if (tw.getKonto() == null || tw.getKontoZiel() == null) throw new ValidationException("Eine Umbuchung benötigt ein Quell- und Zielkonto.");
                if (tw.getBudget() != null || tw.getBudgetZiel() != null) throw new ValidationException("Eine Umbuchung darf keine Budgets enthalten.");
            }
            case 4, 6 ->
            {
                if (tw.getBudget() == null) throw new ValidationException("Budgetzuweisungen und Budgetkürzungen benötigen ein Budget.");
                if (tw.getKonto() != null || tw.getKontoZiel() != null || tw.getBudgetZiel() != null) throw new ValidationException("Budgetzuweisungen und Budgetkürzungen dürfen keine Konten oder Zielbudgets enthalten.");
            }
            case 5 ->
            {
                if (tw.getBudget() == null || tw.getBudgetZiel() == null) throw new ValidationException("Eine Budgetumbuchung benötigt ein Quell- und Zielbudget.");
                if (tw.getKonto() != null || tw.getKontoZiel() != null) throw new ValidationException("Eine Budgetumbuchung darf keine Konten enthalten.");
            }
            default -> throw new ValidationException("Unbekannte Transaktionsart.");
        }
    }

    public LocalDate mapBuchungstag(int zahlungsjahr, int zahlungsmonat, int zahlungstag)
    {
        LocalDate datum                  = LocalDate.of(zahlungsjahr, zahlungsmonat, 1);
        int       zahlungstagAbgesichert = Math.min(zahlungstag, datum.lengthOfMonth()); //letzter tag des monats, falls zahlungstag größer ist (z.B. 30 im Februar -> 28/29)

        return LocalDate.of(zahlungsjahr, zahlungsmonat, zahlungstagAbgesichert);
    }
}
