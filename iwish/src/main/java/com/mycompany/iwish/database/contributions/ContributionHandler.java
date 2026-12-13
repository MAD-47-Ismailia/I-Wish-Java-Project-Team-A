package com.mycompany.iwish.database.contributions;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public interface ContributionHandler {

    int addContribution(int contributorId, int wishId, BigDecimal amount) throws SQLException;

    List<Contribution> getContributionsByWish(int userId, int wishId) throws SQLException;

    List<Contribution> getMyContributions(int contributorId) throws SQLException;

    BigDecimal getAllContributions(int contributorId) throws SQLException;

    Contribution getContributionById(int contributorId, int contributionId) throws SQLException;

    BigDecimal getTotalContributions(int userId, int wishId) throws SQLException;

    boolean updateContribution(int contributorId, int contributionId, BigDecimal newAmount) throws SQLException;

    boolean deleteContribution(int contributorId, int contributionId) throws SQLException;
}
