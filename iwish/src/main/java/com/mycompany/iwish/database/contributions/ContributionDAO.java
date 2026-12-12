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

    public int addContribution(int contributorId, int wishId, BigDecimal amount)
            throws SQLException {
        String sql = "INSERT INTO Contributions (contributor_id, wish_id, amount) VALUES (?, ?, ?)";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, contributorId);
            stmt.setInt(2, wishId);
            stmt.setBigDecimal(3, amount);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Contribution ID not generated");
                }
                return keys.getInt(1);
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