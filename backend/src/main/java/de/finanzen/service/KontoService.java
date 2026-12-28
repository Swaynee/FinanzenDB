
package de.finanzen.service;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Konto;
import de.finanzen.repository.KontoRepository;

public class KontoService
{
    private static final Logger   LOGGER = Logger.getLogger(KontoService.class.getName());
    private final KontoRepository kontoRepository;

    public KontoService(KontoRepository kontoRepository)
    {
        this.kontoRepository = kontoRepository;
    }

    public List<Konto> getAlleAktiven() throws SQLException
    {
        return kontoRepository.getAlleAktiven();
    }

    public Konto getById(int konto_id) throws SQLException
    {
        if (konto_id <= 0) throw new ValidationException("Die Konto-ID muss größer als 0 sein.");
        return kontoRepository.getById(konto_id);
    }

    public boolean erstelle(Konto konto) throws SQLException
    {
        validiere(konto);

        if (konto.getId() != 0) throw new ValidationException("Ein neues Konto darf noch keine ID besitzen.");

        boolean erfolgreich = kontoRepository.save(konto);
        if (erfolgreich) LOGGER.log(Level.INFO, "Konto erstellt: {0}", konto.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(Konto konto) throws SQLException
    {
        validiere(konto);

        if (konto.getId() <= 0) throw new ValidationException("Das Konto besitzt keine gültige ID.");

        Konto vorhanden = kontoRepository.getById(konto.getId());
        if (vorhanden == null) throw new EntityNotFoundException("Das Konto konnte nicht geöffnet werden.");

        boolean erfolgreich = kontoRepository.save(konto);
        if (erfolgreich) LOGGER.log(Level.INFO, "Konto aktualisiert: {0}", konto.getId());
        return erfolgreich;
    }

    public boolean deaktiviere(int konto_id) throws SQLException
    {
        Konto konto = getById(konto_id);

        if (konto == null) throw new EntityNotFoundException("Das Konto wurde nicht gefunden.");
        if (!konto.istAktiv()) return true;

        boolean erfolgreich = kontoRepository.delete(konto);
        if (erfolgreich) LOGGER.log(Level.INFO, "Konto deaktiviert: {0}", konto_id);
        return erfolgreich;
    }

    private void validiere(Konto konto)
    {
        if (konto == null) throw new ValidationException("Das Konto darf nicht null sein.");
        if (konto.getName() == null || konto.getName().trim().isEmpty()) throw new ValidationException("Der Kontoname darf nicht leer sein.");
        if (konto.getKontoArt() == null || konto.getKontoArt().trim().isEmpty()) throw new ValidationException("Die Kontoart darf nicht leer sein.");

        if (konto.getName().length() > 100) throw new ValidationException("Der Kontoname darf maximal 100 Zeichen besitzen.");
        if (konto.getKontoArt().length() > 30) throw new ValidationException("Die Kontoart darf maximal 30 Zeichen besitzen.");
        if (konto.getIban() != null && konto.getIban().length() > 50) throw new ValidationException("Die IBAN darf maximal 50 Zeichen besitzen.");
        if (konto.getBic() != null && konto.getBic().length() > 50) throw new ValidationException("Der BIC darf maximal 50 Zeichen besitzen.");
        if (konto.getBank() != null && konto.getBank().length() > 50) throw new ValidationException("Der Bankname darf maximal 50 Zeichen besitzen.");
    }
}
