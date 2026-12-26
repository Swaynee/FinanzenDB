package de.finanzen.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.database.DatabaseTransaction;
import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Buchung;
import de.finanzen.model.Budget;
import de.finanzen.model.BudgetBuchung;
import de.finanzen.model.Konto;
import de.finanzen.model.Transaktion;
import de.finanzen.model.TransaktionWiederkehrend;
import de.finanzen.model.Transaktionsart;

public class FinanzenService
{
    private static final Logger                   LOGGER = Logger.getLogger(FinanzenService.class.getName());
    private final TransaktionService              transaktionService;
    private final BuchungService                  buchungService;
    private final BudgetBuchungService            budgetBuchungService;
    private final TransaktionWiederkehrendService transaktionWiederkehrendService;

    public FinanzenService(TransaktionService transaktionService, BuchungService buchungService, BudgetBuchungService budgetBuchungService, TransaktionWiederkehrendService transaktionWiederkehrendService)
    {
        this.transaktionService              = transaktionService;
        this.buchungService                  = buchungService;
        this.budgetBuchungService            = budgetBuchungService;
        this.transaktionWiederkehrendService = transaktionWiederkehrendService;
    }

    public boolean erstelleTransaktion(Transaktion transaktion, List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen) throws SQLException
    {
        validiereTransaktion(transaktion, buchungen, budgetBuchungen);

        try (DatabaseTransaction tr = new DatabaseTransaction())
        {
            Connection con = tr.getConnection();
            boolean    transaktionErfolgreich, buchungErfolgreich, budgetBuchungErfolgreich;

            transaktionErfolgreich = transaktionService.erstelle(transaktion, con);
            if (!transaktionErfolgreich) return false;

            for (Buchung buchung : buchungen)
            {
                buchung.setTransaktion(transaktion);

                buchungErfolgreich = buchungService.erstelle(buchung, con);
                if (!buchungErfolgreich) return false;
            }

            for (BudgetBuchung budgetBuchung : budgetBuchungen)
            {
                budgetBuchung.setTransaktion(transaktion);

                budgetBuchungErfolgreich = budgetBuchungService.erstelle(budgetBuchung, con);
                if (!budgetBuchungErfolgreich) return false;
            }

            tr.commit();
            return true;
        }
    }

    public boolean aktualisiereTransaktion(Transaktion transaktion, List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen) throws SQLException
    {
        validiereTransaktion(transaktion, buchungen, budgetBuchungen);

        try (DatabaseTransaction tr = new DatabaseTransaction())
        {
            Connection con = tr.getConnection();

            Transaktion vorhanden = transaktionService.getById(transaktion.getId());
            if (vorhanden == null) throw new EntityNotFoundException("Transaktion nicht gefunden.");

            transaktion.setTransaktionWiederkehrend(vorhanden.getTransaktionWiederkehrend());
            if (!transaktionService.aktualisiere(transaktion, con)) return false;
            if (!aktualisiereBuchungen(transaktion, buchungen, con)) return false;
            if (!aktualisiereBudgetBuchungen(transaktion, budgetBuchungen, con)) return false;

            tr.commit();
            return true;
        }
    }

    private boolean aktualisiereBuchungen(Transaktion transaktion, List<Buchung> buchungen, Connection con) throws SQLException
    {
        List<Buchung> vorhandeneBuchungen = buchungService.getByTransaktionId(transaktion.getId(), con);

        Set<Long> vorhandeneIds  = new HashSet<>();
        Set<Long> uebergebeneIds = new HashSet<>();

        for (Buchung buchung : vorhandeneBuchungen) vorhandeneIds.add(buchung.getId());

        for (Buchung buchung : buchungen)
        {
            buchung.setTransaktion(transaktion);

            if (buchung.getId() == 0)
            {
                if (!buchungService.erstelle(buchung, con)) return false;
            }
            else
            {
                if (!vorhandeneIds.contains(buchung.getId())) throw new ValidationException("Die Buchung gehört nicht zur Transaktion.");
                if (!uebergebeneIds.add(buchung.getId())) throw new ValidationException("Buchungs-ID mehrfach übergeben.");
                if (!buchungService.aktualisiere(buchung, con)) return false;
            }
        }

        for (Buchung buchung : vorhandeneBuchungen)
        {
            if (!uebergebeneIds.contains(buchung.getId()))
            {
                if (!buchungService.loesche(buchung.getId(), con)) return false;
            }
        }
        return true;
    }

    private boolean aktualisiereBudgetBuchungen(Transaktion transaktion, List<BudgetBuchung> budgetBuchungen, Connection con) throws SQLException
    {
        List<BudgetBuchung> vorhandeneBudgetBuchungen = budgetBuchungService.getByTransaktionId(transaktion.getId(), con);

        Set<Long> vorhandeneIds  = new HashSet<>();
        Set<Long> uebergebeneIds = new HashSet<>();

        for (BudgetBuchung budgetBuchung : vorhandeneBudgetBuchungen) vorhandeneIds.add(budgetBuchung.getId());

        for (BudgetBuchung budgetBuchung : budgetBuchungen)
        {
            budgetBuchung.setTransaktion(transaktion);

            if (budgetBuchung.getId() == 0)
            {
                if (!budgetBuchungService.erstelle(budgetBuchung, con)) return false;
            }
            else
            {
                if (!vorhandeneIds.contains(budgetBuchung.getId())) throw new ValidationException("Die Budgetbuchung gehört nicht zur Transaktion.");
                if (!uebergebeneIds.add(budgetBuchung.getId())) throw new ValidationException("Budgetbuchungs-ID mehrfach übergeben.");
                if (!budgetBuchungService.aktualisiere(budgetBuchung, con)) return false;
            }
        }

        for (BudgetBuchung budgetBuchung : vorhandeneBudgetBuchungen)
        {
            if (!uebergebeneIds.contains(budgetBuchung.getId()))
            {
                if (!budgetBuchungService.loesche(budgetBuchung.getId(), con)) return false;
            }
        }
        return true;
    }

    public boolean kontenUmbuchen(Transaktion transaktion, BigDecimal betrag, Konto quellKonto, Konto zielKonto) throws SQLException
    {
        try (DatabaseTransaction tr = new DatabaseTransaction())
        {
            Connection con = tr.getConnection();

            boolean transaktionErfolgreich = transaktionService.erstelle(transaktion, con);
            if (!transaktionErfolgreich) return false;

            boolean erfolgreich = kontenUmbuchen(transaktion, betrag, quellKonto, zielKonto, con);
            if (!erfolgreich) return false;

            tr.commit();
            return true;
        }
    }

    private boolean kontenUmbuchen(Transaktion transaktion, BigDecimal betrag, Konto quellKonto, Konto zielKonto, Connection con) throws SQLException
    {
        boolean buchungQuelleErfolgreich;

        Buchung vonQuellKonto = erstelleBuchung(transaktion, quellKonto, betrag.negate());
        buchungQuelleErfolgreich = buchungService.erstelle(vonQuellKonto, con);
        if (!buchungQuelleErfolgreich) return false;

        Buchung aufZielKonto = erstelleBuchung(transaktion, zielKonto, betrag);
        return buchungService.erstelle(aufZielKonto, con);
    }

    public boolean budgetsUmbuchen(Transaktion transaktion, BigDecimal betrag, Budget quellBudget, Budget zielBudget) throws SQLException
    {
        try (DatabaseTransaction tr = new DatabaseTransaction())
        {
            Connection con = tr.getConnection();

            boolean transaktionErfolgreich = transaktionService.erstelle(transaktion, con);
            if (!transaktionErfolgreich) return false;

            boolean erfolgreich = budgetsUmbuchen(transaktion, betrag, quellBudget, zielBudget, con);
            if (!erfolgreich) return false;

            tr.commit();
            return true;
        }
    }

    private boolean budgetsUmbuchen(Transaktion transaktion, BigDecimal betrag, Budget quellBudget, Budget zielBudget, Connection con) throws SQLException
    {
        boolean buchungQuelleErfolgreich;

        BudgetBuchung vonQuellBudget = erstelleBudgetBuchung(transaktion, quellBudget, betrag.negate());
        buchungQuelleErfolgreich = budgetBuchungService.erstelle(vonQuellBudget, con);
        if (!buchungQuelleErfolgreich) return false;

        BudgetBuchung aufZielBudget = erstelleBudgetBuchung(transaktion, zielBudget, betrag);
        return budgetBuchungService.erstelle(aufZielBudget, con);
    }

    public boolean erzeugeWiederkehrendeTransaktionen(int jahr, int monat) throws SQLException
    {
        if (monat < 1 || monat > 12) throw new ValidationException("Der Monat muss zwischen 1 und 12 liegen.");
        if (jahr < 1972 || jahr > 2999) throw new ValidationException("Ungültiges Jahr.");

        LocalDate                      gueltigZeitpunkt = transaktionWiederkehrendService.mapBuchungstag(jahr, monat, 1);
        List<TransaktionWiederkehrend> alleGueltigen    = transaktionWiederkehrendService.getAlleGueltige(gueltigZeitpunkt);

        boolean erfolgreich;
        int     angelegt = 0, uebersprungen = 0, fehlgeschlagen = 0;

        for (TransaktionWiederkehrend transaktionWiederkehrend : alleGueltigen)
        {
            try (DatabaseTransaction tr = new DatabaseTransaction())
            {
                Connection con = tr.getConnection();

                Transaktion transaktion      = mapToTransaktion(transaktionWiederkehrend, jahr, monat);
                boolean     existiertBereits = (transaktionService.wiederkehrendeTransaktionExistiertBereits(transaktionWiederkehrend.getId(), transaktion.getPlanungsmonat()));
                if (existiertBereits)
                {
                    uebersprungen++;
                    continue;
                }

                try
                {
                    erfolgreich = transaktionService.erstelle(transaktion, con);
                    if (!erfolgreich) throw new SQLException("Transaktion konnte nicht erstellt werden.");
                }
                catch (SQLException e)
                {
                    if (e.getErrorCode() == 1062) //error code für duplikat/sql unique index
                    {
                        uebersprungen++;
                        continue;
                    }
                    throw e;
                }

                if (transaktionWiederkehrend.getKonto() != null)
                {
                    if (transaktionWiederkehrend.getKontoZiel() != null) //wenn zielkonto vorhanden, dann ist es eine umbuchung
                    {
                        erfolgreich = kontenUmbuchen(transaktion, transaktionWiederkehrend.getBetrag(), transaktionWiederkehrend.getKonto(), transaktionWiederkehrend.getKontoZiel(), con);
                        if (!erfolgreich) throw new SQLException("Umbuchung ist fehlgeschlagen.");
                    }
                    else //ansonsten einfache buchung
                    {
                        Buchung buchung = erstelleBuchung(transaktion, transaktionWiederkehrend.getKonto(), transaktionWiederkehrend.getBetrag());
                        erfolgreich = buchungService.erstelle(buchung, con);
                        if (!erfolgreich) throw new SQLException("Buchung konnte nicht erstellt werden.");
                    }
                }

                if (transaktionWiederkehrend.getBudget() != null)
                {
                    if (transaktionWiederkehrend.getBudgetZiel() != null) //wenn zielbudget vorhanden, dann ist es eine budget umbuchung
                    {
                        erfolgreich = budgetsUmbuchen(transaktion, transaktionWiederkehrend.getBetrag(), transaktionWiederkehrend.getBudget(), transaktionWiederkehrend.getBudgetZiel(), con);
                        if (!erfolgreich) throw new SQLException("Budget Umbuchung ist fehlgeschlagen.");
                    }
                    else //ansonsten einfache budget buchung
                    {
                        BudgetBuchung budgetBuchung = erstelleBudgetBuchung(transaktion, transaktionWiederkehrend.getBudget(), transaktionWiederkehrend.getBetrag());
                        erfolgreich = budgetBuchungService.erstelle(budgetBuchung, con);
                        if (!erfolgreich) throw new SQLException("BudgetBuchung konnte nicht erstellt werden.");
                    }
                }
                tr.commit();
                angelegt++;
            }
            catch (SQLException e)
            {
                fehlgeschlagen++;
                LOGGER.log(Level.WARNING, "Transaktion zu transaktion_wiederkehrend_id: {0}, {1} wurde nicht angelegt", new Object[] { transaktionWiederkehrend.getId(), transaktionWiederkehrend.getBeschreibung() });
                LOGGER.log(Level.WARNING, e.getMessage());
            }
        }
        LOGGER.log(Level.INFO, "Generierung der Transaktionen aus WiederkehrendeTransaktionen abgeschlossen: Erstellt: {0}, Übersprungen: {1}, Fehlgeschlagen: {2}", new Object[] { angelegt, uebersprungen, fehlgeschlagen });
        return (fehlgeschlagen == 0);
    }

    private Buchung erstelleBuchung(Transaktion transaktion, Konto konto, BigDecimal betrag)
    {
        Buchung buchung = new Buchung();
        buchung.setTransaktion(transaktion);
        buchung.setKonto(konto);
        buchung.setBetrag(betrag);
        return buchung;
    }

    private BudgetBuchung erstelleBudgetBuchung(Transaktion transaktion, Budget budget, BigDecimal betrag)
    {
        BudgetBuchung budgetBuchung = new BudgetBuchung();
        budgetBuchung.setTransaktion(transaktion);
        budgetBuchung.setBudget(budget);
        budgetBuchung.setBetrag(betrag);
        return budgetBuchung;
    }

    private Transaktion mapToTransaktion(TransaktionWiederkehrend wiederkehrend, int jahr, int monat)
    {
        LocalDate datum         = transaktionWiederkehrendService.mapBuchungstag(jahr, monat, wiederkehrend.getZahlungstag());
        LocalDate planungsmonat = datum.plusDays(wiederkehrend.getPlanungsmonatVersatz());

        Transaktion transaktion = new Transaktion();
        transaktion.setBeschreibung(wiederkehrend.getBeschreibung());
        transaktion.setDatum(datum);
        transaktion.setPlanungsmonat(planungsmonat);
        transaktion.setTransaktionsart(wiederkehrend.getTransaktionsart());
        transaktion.setTransaktionWiederkehrend(wiederkehrend);
        return transaktion;
    }

    private void validiereTransaktion(Transaktion transaktion, List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen)
    {
        if (buchungen == null || budgetBuchungen == null) throw new ValidationException("Die Buchungslisten dürfen nicht null sein.");
        if (buchungen.isEmpty() && budgetBuchungen.isEmpty()) throw new ValidationException("Eine Transaktion benötigt mindestens eine Buchung.");

        for (Buchung buchung : buchungen) if (buchung == null) throw new ValidationException("Eine Buchung darf nicht null sein.");
        for (BudgetBuchung budgetBuchung : budgetBuchungen) if (budgetBuchung == null) throw new ValidationException("Eine BudgetBuchung darf nicht null sein.");
    }

    public Map<String, Object> getTransaktionMitBuchungen(long transaktion_id) throws SQLException
    {
        Transaktion transaktion = transaktionService.getById(transaktion_id);
        if (transaktion == null) throw new EntityNotFoundException("Transaktion nicht gefunden.");

        return Map.of("transaktion", transaktion, "buchungen", buchungService.getByTransaktionId(transaktion_id), "budgetBuchungen", budgetBuchungService.getByTransaktionId(transaktion_id));
    }

    public List<Map<String, Object>> getAlleTransaktionenMitBuchungen() throws SQLException
    {
        List<Map<String, Object>> ergebnis = new ArrayList<>();

        for (Transaktion transaktion : transaktionService.getAlle())
        {
            ergebnis.add(Map.of("transaktion", transaktion, "buchungen", buchungService.getByTransaktionId(transaktion.getId()), "budgetBuchungen", budgetBuchungService.getByTransaktionId(transaktion.getId())));
        }
        return ergebnis;
    }

    /*
     * Normalisiert den Betrag
     *
     * -Einnahme: absoluter Wert
     * -Ausgabe: absoluter Wert negiert
     * 
     * Der Rest wird durchgelassen.
     */
    public static BigDecimal normalisiereBuchungsbetrag(BigDecimal buchungsBetrag, Transaktionsart transaktionsart) throws SQLException
    {
        // Einnahme
        if (transaktionsart.getId() == 1) return buchungsBetrag.abs();

        // Ausgabe
        if (transaktionsart.getId() == 3) return buchungsBetrag.abs().negate();

        // andere Transaktionsarten Vorzeichen beibehalten
        return buchungsBetrag;
    }
}
