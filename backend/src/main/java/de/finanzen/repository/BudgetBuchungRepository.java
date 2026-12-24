
package de.finanzen.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.database.DatabaseConnection;
import de.finanzen.model.BudgetBuchung;

public class BudgetBuchungRepository
{
    private static final Logger         LOGGER                  = Logger.getLogger(BudgetBuchungRepository.class.getName());
    private final TransaktionRepository transaktionRepository;
    private final BudgetRepository      budgetRepository;

    public BudgetBuchungRepository(TransaktionRepository transaktionRepository, BudgetRepository budgetRepository)
    {
        this.transaktionRepository  = transaktionRepository;
        this.budgetRepository       = budgetRepository;
    }


    public BudgetBuchung getById(long budget_buchung_id) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection()) 
        {
            return getById(budget_buchung_id, con);
        }
    }
    
    public BudgetBuchung getById(long budget_buchung_id, Connection con) throws SQLException
    {
        String sql = "SELECT ";
        sql = sql +     "budget_buchung_id, ";
        sql = sql +     "transaktion_id, ";
        sql = sql +     "budget_id, ";
        sql = sql +     "betrag ";
        sql = sql + "FROM budget_buchung ";
        sql = sql + "WHERE budget_buchung_id = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setLong(1, budget_buchung_id);
            LOGGER.log(Level.FINE,"getById: Query Statement prepared.");

            try (ResultSet rs = stmt.executeQuery())
            {
                if (rs.next())
                {
                    LOGGER.log(Level.FINE,"getById: ResultSet retrieved successfully.");
                    return mapResultSetToBudgetBuchung(rs, con);
                }
            }
        }
        return null;
    }


    public List<BudgetBuchung> getAlle() throws SQLException 
    {
        try (Connection con = DatabaseConnection.getConnection()) 
        {
            return getAlle(con);
        }
    }

    public List<BudgetBuchung> getAlle(Connection con) throws SQLException
    {
        String sql = "SELECT ";
        sql = sql +     "budget_buchung_id, ";
        sql = sql +     "transaktion_id, ";
        sql = sql +     "budget_id, ";
        sql = sql +     "betrag ";
        sql = sql + "FROM budget_buchung";

        List<BudgetBuchung> budgetBuchungen = new ArrayList<>();

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            LOGGER.log(Level.FINE,"getAlle: Query Statement prepared.");

            try (ResultSet rs = stmt.executeQuery())
            {
                while (rs.next())
                {
                    budgetBuchungen.add(mapResultSetToBudgetBuchung(rs, con));
                }
            }
        }

        LOGGER.log(Level.FINE,"getAlle: ResultSet retrieved successfully.");
        return budgetBuchungen;
    }



    public boolean save(BudgetBuchung budgetBuchung) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection()) 
        {
            return save(budgetBuchung, con);
        }
    }

    public boolean save(BudgetBuchung budgetBuchung, Connection con) throws SQLException
    {
        if (budgetBuchung.getId() == 0) return insert(budgetBuchung, con);
        return update(budgetBuchung, con);
    }

    private boolean insert(BudgetBuchung budgetBuchung, Connection con) throws SQLException
    {
        String sql = "INSERT INTO budget_buchung ";
        sql = sql +     "(transaktion_id, budget_id, betrag) ";
        sql = sql + "VALUES (?, ?, ?)";

        try (PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
        {
            stmt.setLong(1, budgetBuchung.getTransaktion().getId());
            stmt.setInt(2, budgetBuchung.getBudget().getId());
            stmt.setBigDecimal(3, budgetBuchung.getBetrag());

            LOGGER.log(Level.FINE,"insert: Query Statement prepared.");

            int rc = stmt.executeUpdate();
            if (rc < 1) return false;

            try (ResultSet rs = stmt.getGeneratedKeys())
            {
                if (rs.next())
                {
                    budgetBuchung.setId(rs.getLong(1));
                    LOGGER.log(Level.FINE,"insert: Insert executed successfully.");
                    return true;
                }
            }
        }
        return false;
    }

    private boolean update(BudgetBuchung budgetBuchung, Connection con) throws SQLException
    {
        String sql = "UPDATE budget_buchung ";
        sql = sql +     "SET ";
        sql = sql +         "transaktion_id = ?, ";
        sql = sql +         "budget_id = ?, ";
        sql = sql +         "betrag = ? ";
        sql = sql + "WHERE budget_buchung_id = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setLong(1, budgetBuchung.getTransaktion().getId());
            stmt.setInt(2, budgetBuchung.getBudget().getId());
            stmt.setBigDecimal(3, budgetBuchung.getBetrag());
            stmt.setLong(4, budgetBuchung.getId());

            LOGGER.log(Level.FINE,"update: Query Statement prepared.");

            int rc = stmt.executeUpdate();
            if (rc < 1) return false;

            LOGGER.log(Level.FINE,"update: Update executed successfully.");
            return true;
        }
    }


    public boolean delete(BudgetBuchung budgetBuchung) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection()) 
        {
            return delete(budgetBuchung, con);
        }
    }

    public boolean delete(BudgetBuchung budgetBuchung, Connection con) throws SQLException
    {
        String sql = "DELETE FROM budget_buchung WHERE budget_buchung_id = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setLong(1, budgetBuchung.getId());
            LOGGER.log(Level.FINE,"delete: Query Statement prepared.");

            int rc = stmt.executeUpdate();
            if (rc < 1) return false;

            LOGGER.log(Level.FINE,"delete: Delete executed successfully.");
            return true;
        }
    }

    public List<BudgetBuchung> getByTransaktionId(long transaktion_id) throws SQLException
    {
        try (Connection con = DatabaseConnection.getConnection())
        {
            return getByTransaktionId(transaktion_id, con);
        }
    }

    public List<BudgetBuchung> getByTransaktionId(long transaktion_id, Connection con) throws SQLException
    {
        String sql = "SELECT ";
        sql = sql +     "budget_buchung_id, ";
        sql = sql +     "transaktion_id, ";
        sql = sql +     "budget_id, ";
        sql = sql +     "betrag ";
        sql = sql + "FROM budget_buchung ";
        sql = sql + "WHERE transaktion_id = ?";

        List<BudgetBuchung> budgetBuchungen = new ArrayList<>();

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setLong(1, transaktion_id);
            LOGGER.log(Level.FINE, "getByTransaktionId: Query Statement prepared.");

            try (ResultSet rs = stmt.executeQuery())
            {
                while (rs.next()) budgetBuchungen.add(mapResultSetToBudgetBuchung(rs, con));
            }
        }
        return budgetBuchungen;
    }

    public int deleteByTransaktionId(long transaktion_id, Connection con) throws SQLException
    {
        String sql = "DELETE FROM budget_buchung WHERE transaktion_id = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql))
        {
            stmt.setLong(1, transaktion_id);

            int rc = stmt.executeUpdate();
            LOGGER.log(Level.FINE, "BudgetBuchungen gelöscht: {0}", rc);
            return rc;
        }
    }


    private BudgetBuchung mapResultSetToBudgetBuchung(ResultSet rs, Connection con) throws SQLException
    {
        BudgetBuchung budgetBuchung = new BudgetBuchung();

        budgetBuchung.setId(rs.getLong("budget_buchung_id"));

        long transaktion_id = rs.getLong("transaktion_id");
        budgetBuchung.setTransaktion(transaktionRepository.getById(transaktion_id, con));

        int budget_id = rs.getInt("budget_id");
        budgetBuchung.setBudget(budgetRepository.getById(budget_id, con));

        budgetBuchung.setBetrag(rs.getBigDecimal("betrag"));

        return budgetBuchung;
    }
}
