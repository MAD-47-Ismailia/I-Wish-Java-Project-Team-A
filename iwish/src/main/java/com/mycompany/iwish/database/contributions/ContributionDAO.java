package com.mycompany.iwish.database.contributions;

import com.mycompany.iwish.database.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ContributionDAO {

    /**
     * Inserts a contribution while holding a lock on its wish row. This makes
     * the funding-limit check and INSERT one atomic operation across all clients.
     */
    public int addContribution(int contributorId, int wishId, BigDecimal amount)
            throws SQLException {
        String wishSql = "SELECT i.price FROM Wishes w "
                + "JOIN Items i ON i.item_id = w.item_id "
                + "WHERE w.wish_id = ? FOR UPDATE";
        String deliverySql = "SELECT 1 FROM Gift_Deliveries WHERE wish_id = ? LIMIT 1";
        String totalSql = "SELECT COALESCE(SUM(amount), 0.00) AS total "
                + "FROM Contributions WHERE wish_id = ?";
        String insertSql = "INSERT INTO Contributions (contributor_id, wish_id, amount) "
                + "VALUES (?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {
            // The wish row is the per-wish mutex shared by every server thread.
            con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            con.setAutoCommit(false);
            try {
                BigDecimal wishPrice;
                try (PreparedStatement wishStmt = con.prepareStatement(wishSql)) {
                    wishStmt.setInt(1, wishId);
                    try (ResultSet rs = wishStmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Wish does not exist");
                        }
                        wishPrice = rs.getBigDecimal("price");
                    }
                }

                // The same wish-row lock is also acquired by gift delivery. This makes
                // the delivered check atomic with respect to both operations.
                try (PreparedStatement deliveryStmt = con.prepareStatement(deliverySql)) {
                    deliveryStmt.setInt(1, wishId);
                    try (ResultSet rs = deliveryStmt.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalArgumentException(
                                    "This gift has already been delivered. Contributions are closed.");
                        }
                    }
                }

                BigDecimal currentTotal;
                try (PreparedStatement totalStmt = con.prepareStatement(totalSql)) {
                    totalStmt.setInt(1, wishId);
                    try (ResultSet rs = totalStmt.executeQuery()) {
                        rs.next();
                        currentTotal = rs.getBigDecimal("total");
                    }
                }

                BigDecimal newTotal = currentTotal.add(amount);
                if (currentTotal.compareTo(wishPrice) >= 0) {
                    throw new IllegalArgumentException("This wish is already fully funded.");
                }
                if (newTotal.compareTo(wishPrice) > 0) {
                    throw new IllegalArgumentException("Contribution exceeds the remaining amount.");
                }

                int contributionId;
                try (PreparedStatement insertStmt = con.prepareStatement(
                        insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    insertStmt.setInt(1, contributorId);
                    insertStmt.setInt(2, wishId);
                    insertStmt.setBigDecimal(3, amount);
                    insertStmt.executeUpdate();
                    try (ResultSet keys = insertStmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Contribution ID not generated");
                        }
                        contributionId = keys.getInt(1);
                    }
                }

                con.commit();
                return contributionId;
            } catch (SQLException | RuntimeException ex) {
                try {
                    con.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
                throw ex;
            }
        }
    }

    public List<Contribution> getContributionsByWish(int wishId) throws SQLException {
        String sql = "SELECT contribution_id, contributor_id, wish_id, amount "
                + "FROM Contributions WHERE wish_id = ? ORDER BY contribution_id DESC";
        List<Contribution> result = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapContribution(rs));
                }
            }
        }
        return result;
    }

    public List<Contribution> getMyContributions(int contributorId) throws SQLException {
        String sql = "SELECT contribution_id, contributor_id, wish_id, amount "
                + "FROM Contributions WHERE contributor_id = ? ORDER BY contribution_id DESC";
        List<Contribution> result = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, contributorId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapContribution(rs));
                }
            }
        }
        return result;
    }

    /** Returns the sum of every contribution made by one user across all wishes. */
    public BigDecimal getAllContributions(int contributorId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0.00) AS total "
                + "FROM Contributions WHERE contributor_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, contributorId);
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getBigDecimal("total");
            }
        }
    }

    public Contribution getContributionById(int contributionId) throws SQLException {
        String sql = "SELECT contribution_id, contributor_id, wish_id, amount "
                + "FROM Contributions WHERE contribution_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, contributionId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapContribution(rs) : null;
            }
        }
    }

    public BigDecimal getTotalContributions(int wishId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0.00) AS total FROM Contributions WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getBigDecimal("total");
            }
        }
    }

    public boolean updateContribution(int contributorId, int contributionId,
            BigDecimal newAmount) throws SQLException {
        String sql = "UPDATE Contributions SET amount = ? "
                + "WHERE contribution_id = ? AND contributor_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setBigDecimal(1, newAmount);
            stmt.setInt(2, contributionId);
            stmt.setInt(3, contributorId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean deleteContribution(int contributorId, int contributionId) throws SQLException {
        String sql = "DELETE FROM Contributions WHERE contribution_id = ? AND contributor_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, contributionId);
            stmt.setInt(2, contributorId);
            return stmt.executeUpdate() > 0;
        }
    }

    public Integer getWishOwnerId(int wishId) throws SQLException {
        String sql = "SELECT user_id FROM Wishes WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("user_id") : null;
            }
        }
    }

    // The target price of the item behind this wish. Returns null if the wish does not exist.
    public BigDecimal getWishPrice(int wishId) throws SQLException {
        String sql = "SELECT i.price FROM Wishes w "
                + "JOIN Items i ON w.item_id = i.item_id "
                + "WHERE w.wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("price") : null;
            }
        }
    }

    // All distinct user ids that have contributed to this wish
    public List<Integer> getContributorIds(int wishId) throws SQLException {
        String sql = "SELECT DISTINCT contributor_id FROM Contributions WHERE wish_id = ?";
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    public boolean areAcceptedFriends(int userId, int otherUserId) throws SQLException {
        String sql = "SELECT 1 FROM Friendships WHERE status = 'ACCEPTED' "
                + "AND ((requester_id = ? AND receiver_id = ?) "
                + "OR (requester_id = ? AND receiver_id = ?)) LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, otherUserId);
            stmt.setInt(3, otherUserId);
            stmt.setInt(4, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Contribution mapContribution(ResultSet rs) throws SQLException {
        Contribution c = new Contribution();
        c.setContributionId(rs.getInt("contribution_id"));
        c.setContributorId(rs.getInt("contributor_id"));
        c.setWishId(rs.getInt("wish_id"));
        c.setAmount(rs.getBigDecimal("amount"));
        return c;
    }
}