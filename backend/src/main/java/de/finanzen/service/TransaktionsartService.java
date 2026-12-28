
package de.finanzen.service;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Transaktionsart;
import de.finanzen.repository.TransaktionsartRepository;

public class TransaktionsartService
{
    private static final Logger             LOGGER = Logger.getLogger(TransaktionsartService.class.getName());
    private final TransaktionsartRepository transaktionsartRepository;

    public TransaktionsartService(TransaktionsartRepository transaktionsartRepository)
    {
        this.transaktionsartRepository = transaktionsartRepository;
    }

    public List<Transaktionsart> getAlle() throws SQLException
    {
        return transaktionsartRepository.getAlle();
    }

    public Transaktionsart getById(int transaktionsart_id) throws SQLException
    {
        if (transaktionsart_id <= 0) throw new ValidationException("Die Transaktionsart-ID muss größer als 0 sein.");
        return transaktionsartRepository.getById(transaktionsart_id);
    }

    public boolean erstelle(Transaktionsart transaktionsart) throws SQLException
    {
        validiere(transaktionsart);

        if (transaktionsart.getId() != 0) throw new ValidationException("Eine neue Transaktionsart darf noch keine ID besitzen.");

        boolean erfolgreich = transaktionsartRepository.save(transaktionsart);
        if (erfolgreich) LOGGER.log(Level.INFO, "Transaktionsart erstellt: {0}", transaktionsart.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(Transaktionsart transaktionsart) throws SQLException
    {
        validiere(transaktionsart);

        if (transaktionsart.getId() <= 0) throw new ValidationException("Die Transaktionsart besitzt keine gültige ID.");

        Transaktionsart vorhanden = transaktionsartRepository.getById(transaktionsart.getId());
        if (vorhanden == null) throw new EntityNotFoundException("Transaktionsart nicht gefunden.");

        boolean erfolgreich = transaktionsartRepository.save(transaktionsart);
        if (erfolgreich) LOGGER.log(Level.INFO, "Transaktionsart aktualisiert: {0}", transaktionsart.getId());
        return erfolgreich;
    }

    private void validiere(Transaktionsart transaktionsart)
    {
        if (transaktionsart == null) throw new ValidationException("Die Transaktionsart darf nicht null sein.");
        if (transaktionsart.getName() == null || transaktionsart.getName().trim().isEmpty()) throw new ValidationException("Der Transaktionsartname darf nicht leer sein.");

        if (transaktionsart.getName().length() > 50) throw new ValidationException("Die Transaktionsart darf maximal 50 Zeichen besitzen.");
    }
}
