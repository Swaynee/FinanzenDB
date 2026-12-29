package de.finanzen.repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.database.DatabaseConnection;
import de.finanzen.model.Transaktion;

public class TransaktionRepository
{
    private static final Logger                      LOGGER = Logger.getLogger(TransaktionRepository.class.getName());
    private final TransaktionsartRepository          transaktionsartRepository;
    private final TransaktionWiederkehrendRepository transaktionWiederkehrendRepository;

    public TransaktionRepository(TransaktionsartRepository transaktionsartRepository, TransaktionWiederkehrendRepository transaktionWiederkehrendRepository)
    {
        this.transaktionsartRepository          = transaktionsartRepository;
        this.transaktionWiederkehrendRepository = transaktionWiederkehrendRepository;
    }

    public Transaktion getById(long transaktion_id) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return getById(transaktion_id, con);
        }
    }

    public Transaktion getById(long transaktion_id, Connection con) throws SQLException
    {
        String sql = "SELECT ";
        sql = sql + "transaktion_id, ";
        sql = sql + "transaktionsart_id, ";
        sql = sql + "transaktion_wiederkehrend_id, ";
        sql = sql + "datum, ";
        sql = sql + "planungsmonat, ";
        sql = sql + "beschreibung ";
        sql = sql + "FROM transaktion ";
        sql = sql + "WHERE transaktion_id = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setLong(1, transaktion_id);
            LOGGER.log(Level.FINE, "getById: Query Statement prepared.");

            try (ResultSet rs = stmt.executeQuery())
            {
                if (rs.next())
                {
                    LOGGER.log(Level.FINE, "getById: ResultSet retrieved successfully.");
                    return mapResultSetToTransaktion(rs, con);
                }
            }
        }
        return null;
    }

    public List<Transaktion> getAlle() throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return getAlle(con);
        }
    }

    public List<Transaktion> getAlle(Connection con) throws SQLException
    {
        String sql = "SELECT ";
        sql = sql +     "transaktion_id, ";
        sql = sql +     "transaktionsart_id, ";
        sql = sql +     "transaktion_wiederkehrend_id, ";
        sql = sql +     "datum, ";
        sql = sql +     "planungsmonat, ";
        sql = sql +     "beschreibung ";
        sql = sql + "FROM transaktion";

        List<Transaktion> transaktionen = new ArrayList<>();

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            LOGGER.log(Level.FINE, "getAlle: Query Statement prepared.");

            try (ResultSet rs = stmt.executeQuery())
            {
                while (rs.next()) transaktionen.add(mapResultSetToTransaktion(rs, con));
            }
        }

        LOGGER.log(Level.FINE, "getAlle: ResultSet retrieved successfully.");
        return transaktionen;
    }

    public boolean save(Transaktion transaktion) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return save(transaktion, con);
        }
    }

    public boolean save(Transaktion transaktion, Connection con) throws SQLException
    {
        if (transaktion.getId() == 0) return insert(transaktion, con);
        return update(transaktion, con);
    }

    private boolean insert(Transaktion transaktion, Connection con) throws SQLException
    {
        String sql = "INSERT INTO transaktion ";
        sql = sql + "(transaktionsart_id, transaktion_wiederkehrend_id, datum, planungsmonat, beschreibung) ";
        sql = sql + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {
            stmt.setInt(1, transaktion.getTransaktionsart().getId());

            if (transaktion.getTransaktionWiederkehrend() != null)  stmt.setInt(2, transaktion.getTransaktionWiederkehrend().getId());
            else                                                    stmt.setNull(2, Types.INTEGER);

            stmt.setDate(3, Date.valueOf(transaktion.getDatum()));
            stmt.setDate(4, Date.valueOf(transaktion.getPlanungsmonat()));
            stmt.setString(5, transaktion.getBeschreibung());

            LOGGER.log(Level.FINE, "insert: Query Statement prepared.");

            int rc = stmt.executeUpdate();
            if (rc < 1) return false;

            try (ResultSet rs = stmt.getGeneratedKeys())
            {
                if (rs.next())
                {
                    transaktion.setId(rs.getLong(1));
                    LOGGER.log(Level.FINE, "insert: Insert executed successfully.");
                    return true;
                }
            }
        }
        return false;
    }

    private boolean update(Transaktion transaktion, Connection con) throws SQLException
    {
        String sql = "UPDATE transaktion ";
        sql = sql + "SET ";
        sql = sql + "transaktionsart_id = ?, ";
        sql = sql + "transaktion_wiederkehrend_id = ?, ";
        sql = sql + "datum = ?, ";
        sql = sql + "planungsmonat = ?, ";
        sql = sql + "beschreibung = ? ";
        sql = sql + "WHERE transaktion_id = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setInt(1, transaktion.getTransaktionsart().getId());

            if (transaktion.getTransaktionWiederkehrend() != null)  stmt.setInt(2, transaktion.getTransaktionWiederkehrend().getId());
            else                                                    stmt.setNull(2, Types.INTEGER);

            stmt.setDate(3, Date.valueOf(transaktion.getDatum()));
            stmt.setDate(4, Date.valueOf(transaktion.getPlanungsmonat()));
            stmt.setString(5, transaktion.getBeschreibung());
            stmt.setLong(6, transaktion.getId());

            LOGGER.log(Level.FINE, "update: Query Statement prepared.");

            int rc = stmt.executeUpdate();
            if (rc < 1) return false;

            LOGGER.log(Level.FINE, "update: Update executed successfully.");
            return true;
        }
    }

    public boolean delete(Transaktion transaktion) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return delete(transaktion, con);
        }
    }

    public boolean delete(Transaktion transaktion, Connection con) throws SQLException
    {
        String sql = "DELETE FROM transaktion WHERE transaktion_id = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setLong(1, transaktion.getId());
            LOGGER.log(Level.FINE, "delete: Query Statement prepared.");

            int rc = stmt.executeUpdate();
            if (rc < 1) return false;

            LOGGER.log(Level.FINE, "delete: Delete executed successfully.");
            return true;
        }
    }

    private Transaktion mapResultSetToTransaktion(ResultSet rs, Connection con) throws SQLException
    {
        Transaktion transaktion = new Transaktion();

        transaktion.setId(rs.getLong("transaktion_id"));

        int transaktionsart_id = rs.getInt("transaktionsart_id");
        transaktion.setTransaktionsart(transaktionsartRepository.getById(transaktionsart_id, con));

        int transaktion_wiederkehrend_id = rs.getInt("transaktion_wiederkehrend_id");
        if (!rs.wasNull()) transaktion.setTransaktionWiederkehrend(transaktionWiederkehrendRepository.getById(transaktion_wiederkehrend_id, con));

        transaktion.setDatum(rs.getDate("datum").toLocalDate());
        transaktion.setPlanungsmonat(rs.getDate("planungsmonat").toLocalDate());
        transaktion.setBeschreibung(rs.getString("beschreibung"));

        return transaktion;
    }

    public boolean wiederkehrendeTransaktionExistiertBereits(int transaktion_wiederkehrend_id, LocalDate planungsmonat) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return wiederkehrendeTransaktionExistiertBereits(transaktion_wiederkehrend_id, planungsmonat, con);
        }
    }

    public boolean wiederkehrendeTransaktionExistiertBereits(int transaktion_wiederkehrend_id, LocalDate planungsmonat, Connection con) throws SQLException
    {
        boolean schonVorhanden;
        Date    datum = Date.valueOf(planungsmonat);

        String sql = "SELECT EXISTS ( ";
        sql = sql +     "SELECT 1 ";
        sql = sql +     "FROM Transaktion ";
        sql = sql +     "WHERE transaktion_wiederkehrend_id = ? ";
        sql = sql +     "AND YEAR(planungsmonat) = YEAR(?) ";
        sql = sql +     "AND MONTH(planungsmonat) = MONTH(?) ";
        sql = sql + ") ";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setInt(1, transaktion_wiederkehrend_id);
            stmt.setDate(2, datum);
            stmt.setDate(3, datum);
            LOGGER.log(Level.FINE, "wiederkehrendeTransaktionExistiertBereits: Query Statement prepared.");

            try (ResultSet rs = stmt.executeQuery())
            {
                if (!rs.next()) throw new SQLException("Existenzprüfung lieferte kein Ergebnis.");
                schonVorhanden = rs.getBoolean(1);
            }

            LOGGER.log(Level.FINE, "wiederkehrendeTransaktionExistiertBereits: SQL executed successfully.");
            return schonVorhanden;
        }
    }
}
