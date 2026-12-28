package de.finanzen.service;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.ValidationException;
import de.finanzen.model.Notiz;
import de.finanzen.repository.NotizRepository;

public class NotizService
{
    private static final Logger   LOGGER = Logger.getLogger(NotizService.class.getName());
    private final NotizRepository notizRepository;

    public NotizService(NotizRepository notizRepository)
    {
        this.notizRepository = notizRepository;
    }

    public List<Notiz> getAlle() throws SQLException
    {
        return notizRepository.getAlle();
    }

    public Notiz getById(int notiz_id) throws SQLException
    {
        if (notiz_id <= 0) throw new ValidationException("Die Notiz-ID muss größer als 0 sein.");
        return notizRepository.getById(notiz_id);
    }

    public boolean erstelle(Notiz notiz) throws SQLException
    {
        validiere(notiz);

        if (notiz.getId() != 0) throw new ValidationException("Eine neue Notiz darf noch keine ID besitzen.");

        boolean erfolgreich = notizRepository.save(notiz);
        if (erfolgreich) LOGGER.log(Level.INFO, "Notiz erstellt: {0}", notiz.getId());
        return erfolgreich;
    }

    public boolean aktualisiere(Notiz notiz) throws SQLException
    {
        validiere(notiz);

        if (notiz.getId() <= 0) throw new ValidationException("Die Notiz besitzt keine gültige ID.");

        Notiz vorhanden = notizRepository.getById(notiz.getId());

        if (vorhanden == null) throw new EntityNotFoundException("Notiz nicht gefunden.");

        boolean erfolgreich = notizRepository.save(notiz);
        if (erfolgreich) LOGGER.log(Level.INFO, "Notiz aktualisiert: {0}", notiz.getId());
        return erfolgreich;
    }

    public boolean loesche(int notiz_id) throws SQLException
    {
        Notiz notiz = getById(notiz_id);

        if (notiz == null) throw new EntityNotFoundException("Notiz nicht gefunden.");
        if (notiz.istGeloescht()) return true;

        boolean erfolgreich = notizRepository.delete(notiz);
        if (erfolgreich) LOGGER.log(Level.INFO, "Notiz geloescht: {0}", notiz.getId());
        return erfolgreich;
    }

    private void validiere(Notiz notiz)
    {
        if (notiz == null) throw new ValidationException("Die Notiz darf nicht null sein.");
        if (notiz.getText() == null || notiz.getText().trim().isEmpty()) throw new ValidationException("Der Notiztext darf nicht leer sein.");

        if (notiz.getFaellig() != null && notiz.getFaellig().length() > 50) throw new ValidationException("Die Fälligkeitsangabe darf maximal 50 Zeichen besitzen.");
        if (notiz.getText().getBytes(StandardCharsets.UTF_8).length > 65535) throw new ValidationException("Der Notiztext ist zu lang.");
    }
}
