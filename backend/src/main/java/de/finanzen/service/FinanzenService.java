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

    public boolean erzeugeWiederkehrendeTransaktionen(int jahr, int monat) throws SQLException
    {
        if (monat < 1 || monat > 12) throw new ValidationException("Der Monat muss zwischen 1 und 12 liegen.");
        if (jahr < 1972 || jahr > 2999) throw new ValidationException("Ungültiges Jahr.");

        LocalDate monatsanfang = LocalDate.of(jahr, monat, 1);
        LocalDate monatsende   = monatsanfang.withDayOfMonth(monatsanfang.lengthOfMonth());

        List<TransaktionWiederkehrend> alleGueltigen = transaktionWiederkehrendService.getAlleGueltige(monatsanfang, monatsende);

        int     angelegt = 0, uebersprungen = 0, fehlgeschlagen = 0;

        for (TransaktionWiederkehrend wiederkehrend : alleGueltigen)
        {
            Transaktion transaktion = mapToTransaktion(wiederkehrend, jahr, monat);

            try
            {
                if (transaktionService.wiederkehrendeTransaktionExistiertBereits(wiederkehrend.getId(), transaktion.getPlanungsmonat()))
                {
                    uebersprungen++;
                    continue;
                }

                List<Buchung>       buchungen       = new ArrayList<>();
                List<BudgetBuchung> budgetBuchungen = new ArrayList<>();
                BigDecimal          betrag          = wiederkehrend.getBetrag();

                // Kontobuchungen
                if (wiederkehrend.getKonto() != null)
                {
                    if (wiederkehrend.getKontoZiel() != null)
                    {
                        buchungen.add(erstelleBuchung(transaktion, wiederkehrend.getKonto(), betrag.abs().negate()));
                        buchungen.add(erstelleBuchung(transaktion, wiederkehrend.getKontoZiel(), betrag.abs()));
                    }
                    else
                    {
                        buchungen.add(erstelleBuchung(transaktion, wiederkehrend.getKonto(), betrag));
                    }
                }

                // Budgetbuchungen
                if (wiederkehrend.getBudget() != null)
                {
                    if (wiederkehrend.getBudgetZiel() != null)
                    {
                        budgetBuchungen.add(erstelleBudgetBuchung(transaktion, wiederkehrend.getBudget(), betrag.abs().negate()));
                        budgetBuchungen.add(erstelleBudgetBuchung(transaktion, wiederkehrend.getBudgetZiel(), betrag.abs()));
                    }
                    else
                    {
                        budgetBuchungen.add(erstelleBudgetBuchung(transaktion, wiederkehrend.getBudget(), betrag));
                    }
                }

                if (erstelleTransaktion(transaktion, buchungen, budgetBuchungen)) angelegt++;
                else fehlgeschlagen++;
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
            catch (ValidationException e)
            {
                uebersprungen++;
                LOGGER.log(Level.INFO, "Generierung der Transaktionen aus WiederkehrendeTransaktionen {0} fehlgeschlagen, überspringe...",wiederkehrend.getId());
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
        LocalDate planungsmonat = datum.plusDays(wiederkehrend.getPlanungsmonatVersatz()).withDayOfMonth(1);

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
        if (transaktion == null) throw new ValidationException("Die Transaktion darf nicht null sein.");
        if (transaktion.getTransaktionsart() == null) throw new ValidationException("Die Transaktion benötigt eine Transaktionsart.");

        validiereBuchungslisten(buchungen, budgetBuchungen);

        switch (transaktion.getTransaktionsart().getId())
        {
            case 1, 3 -> validiereEinnahmeAusgabe(buchungen, budgetBuchungen);
            case 2 -> validiereUmbuchung(buchungen, budgetBuchungen);
            case 4, 6 -> validiereBudgetzuweisungKuerzung(buchungen, budgetBuchungen);
            case 5 -> validiereBudgetUmbuchung(buchungen, budgetBuchungen);
            default -> throw new ValidationException("Unbekannte Transaktionsart.");
        }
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

    public static BigDecimal normalisiereBuchungsbetrag(BigDecimal buchungsBetrag, Transaktionsart transaktionsart) throws SQLException
    {
        return switch (transaktionsart.getId())
        {
            case 1, 4 -> buchungsBetrag.abs();
            case 3, 6 -> buchungsBetrag.abs().negate();
            case 2, 5 -> buchungsBetrag;
            default -> throw new ValidationException("Unbekannte Transaktionsart.");
        };
    }

    private void validiereEinnahmeAusgabe(List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen)
    {
        if (buchungen.isEmpty()) throw new ValidationException("Einnahmen und Ausgaben benötigen mindestens eine Kontobuchung.");

        BigDecimal kontosumme  = BigDecimal.ZERO;
        BigDecimal budgetsumme = BigDecimal.ZERO;

        for (Buchung buchung : buchungen) kontosumme = kontosumme.add(buchung.getBetrag().abs());
        for (BudgetBuchung budgetBuchung : budgetBuchungen) budgetsumme = budgetsumme.add(budgetBuchung.getBetrag().abs());

        if (budgetsumme.compareTo(kontosumme) > 0) throw new ValidationException("Die Budgetbuchungen dürfen den Gesamtbetrag der Kontobuchungen nicht überschreiten.");
    }

    private void validiereUmbuchung(List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen)
    {
        if (buchungen.size() != 2) throw new ValidationException("Eine Umbuchung benötigt genau zwei Kontobuchungen.");
        if (!budgetBuchungen.isEmpty()) throw new ValidationException("Eine Kontoumbuchung darf keine Budgetbuchungen enthalten.");

        Buchung ersteBuchung  = buchungen.get(0);
        Buchung zweiteBuchung = buchungen.get(1);

        if (ersteBuchung.getKonto().getId() == zweiteBuchung.getKonto().getId()) throw new ValidationException("Quell- und Zielkonto müssen unterschiedlich sein.");

        BigDecimal summe = ersteBuchung.getBetrag().add(zweiteBuchung.getBetrag());

        if (summe.signum() != 0) throw new ValidationException("Die Summe einer Umbuchung muss 0 sein.");
    }

    private void validiereBudgetzuweisungKuerzung(List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen)
    {
        if (!buchungen.isEmpty()) throw new ValidationException("Eine Budgetzuweisung darf keine Kontobuchungen enthalten.");
        if (budgetBuchungen.isEmpty()) throw new ValidationException("Eine Budgetzuweisung benötigt mindestens eine Budgetbuchung.");
    }

    private void validiereBudgetUmbuchung(List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen)
    {
        if (budgetBuchungen.size() != 2) throw new ValidationException("Eine BudgetUmbuchung benötigt genau zwei Budgetbuchungen.");
        if (!buchungen.isEmpty()) throw new ValidationException("Eine Budgetumbuchung darf keine Kontobuchungen enthalten.");

        BudgetBuchung ersteBuchung  = budgetBuchungen.get(0);
        BudgetBuchung zweiteBuchung = budgetBuchungen.get(1);

        if (ersteBuchung.getBudget().getId() == zweiteBuchung.getBudget().getId()) throw new ValidationException("Quell- und Zielbudget müssen unterschiedlich sein.");

        BigDecimal summe = ersteBuchung.getBetrag().add(zweiteBuchung.getBetrag());

        if (summe.signum() != 0) throw new ValidationException("Die Summe einer BudgetUmbuchung muss 0 sein.");
    }

    private void validiereBuchungslisten(List<Buchung> buchungen, List<BudgetBuchung> budgetBuchungen)
    {
        if (buchungen == null || budgetBuchungen == null) throw new ValidationException("Die Buchungslisten dürfen nicht null sein.");
        if (buchungen.isEmpty() && budgetBuchungen.isEmpty()) throw new ValidationException("Eine Transaktion benötigt mindestens eine Buchung.");

        for (Buchung buchung : buchungen)
        {
            if (buchung == null) throw new ValidationException("Eine Buchung darf nicht null sein.");
            if (buchung.getKonto() == null || buchung.getKonto().getId() <= 0) throw new ValidationException("Ungültiges Buchungskonto.");
            if (buchung.getBetrag() == null || buchung.getBetrag().signum() == 0) throw new ValidationException("Ungültiger Buchungsbetrag.");
        }

        for (BudgetBuchung budgetBuchung : budgetBuchungen)
        {
            if (budgetBuchung == null) throw new ValidationException("Eine BudgetBuchung darf nicht null sein.");
            if (budgetBuchung.getBudget() == null || budgetBuchung.getBudget().getId() <= 0) throw new ValidationException("Ungültiges Buchungsbudget.");
            if (budgetBuchung.getBetrag() == null || budgetBuchung.getBetrag().signum() == 0) throw new ValidationException("Ungültiger Budgetbuchungsbetrag.");
        }

    }
}
