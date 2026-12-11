package com.mycompany.iwish.database.contributions;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class ContributionHandlerImpl implements ContributionHandler {

    private final ContributionDAO contributionDAO = new ContributionDAO();

    @Override
    public int addContribution(int contributorId, int wishId, BigDecimal amount)
            throws SQLException {
        validatePositiveAmount(amount);
        Integer ownerId = contributionDAO.getWishOwnerId(wishId);
        if (ownerId == null) {
            throw new IllegalArgumentException("Wish does not exist");
        }
        if (ownerId == contributorId) {
            throw new IllegalArgumentException("You cannot contribute to your own wish");
        }
        if (!contributionDAO.areAcceptedFriends(contributorId, ownerId)) {
            throw new IllegalArgumentException("You can contribute only to an accepted friend's wish");
        }
        return contributionDAO.addContribution(contributorId, wishId, amount);
    }

    @Override
    public List<Contribution> getContributionsByWish(int userId, int wishId)
            throws SQLException {
        Integer ownerId = contributionDAO.getWishOwnerId(wishId);
        if (ownerId == null) {
            throw new IllegalArgumentException("Wish does not exist");
        }
        if (ownerId != userId && !contributionDAO.areAcceptedFriends(userId, ownerId)) {
            throw new IllegalArgumentException("You are not allowed to view these contributions");
        }
        return contributionDAO.getContributionsByWish(wishId);
    }

    @Override
    public List<Contribution> getMyContributions(int contributorId) throws SQLException {
        return contributionDAO.getMyContributions(contributorId);
    }

    @Override
    public Contribution getContributionById(int contributorId, int contributionId)
            throws SQLException {
        Contribution c = contributionDAO.getContributionById(contributionId);
        if (c != null && c.getContributorId() != contributorId) {
            throw new IllegalArgumentException("You are not allowed to view this contribution");
        }
        return c;
    }

    @Override
    public BigDecimal getTotalContributions(int userId, int wishId) throws SQLException {
        Integer ownerId = contributionDAO.getWishOwnerId(wishId);
        if (ownerId == null) {
            throw new IllegalArgumentException("Wish does not exist");
        }
        if (ownerId != userId && !contributionDAO.areAcceptedFriends(userId, ownerId)) {
            throw new IllegalArgumentException("You are not allowed to view this total");
        }
        return contributionDAO.getTotalContributions(wishId);
    }

    @Override
    public boolean updateContribution(int contributorId, int contributionId,
            BigDecimal newAmount) throws SQLException {
        validatePositiveAmount(newAmount);
        Contribution existing = contributionDAO.getContributionById(contributionId);
        if (existing == null) {
            return false;
        }
        if (existing.getContributorId() != contributorId) {
            throw new IllegalArgumentException("You can update only your own contribution");
        }
        Integer ownerId = contributionDAO.getWishOwnerId(existing.getWishId());
        if (ownerId == null || !contributionDAO.areAcceptedFriends(contributorId, ownerId)) {
            throw new IllegalArgumentException("You can update only while you are accepted friends");
        }
        return contributionDAO.updateContribution(contributorId, contributionId, newAmount);
    }

    @Override
    public boolean deleteContribution(int contributorId, int contributionId) throws SQLException {
        Contribution existing = contributionDAO.getContributionById(contributionId);
        if (existing == null) {
            return false;
        }
        if (existing.getContributorId() != contributorId) {
            throw new IllegalArgumentException("You can delete only your own contribution");
        }
        return contributionDAO.deleteContribution(contributorId, contributionId);
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Contribution amount must be greater than zero");
        }
    }
}
