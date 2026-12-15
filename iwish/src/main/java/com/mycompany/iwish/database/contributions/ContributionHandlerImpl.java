package com.mycompany.iwish.database.contributions;

import com.mycompany.iwish.database.notifications.NotificationService;
import com.mycompany.iwish.database.notifications.NotificationType;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class ContributionHandlerImpl implements ContributionHandler {

    private final ContributionDAO contributionDAO;
    private final NotificationService notificationService;

    public ContributionHandlerImpl() {
        this(new ContributionDAO(), new NotificationService());
    }

    public ContributionHandlerImpl(ContributionDAO contributionDAO, NotificationService notificationService) {
        this.contributionDAO = contributionDAO;
        this.notificationService = notificationService;
    }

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

        int contributionId = contributionDAO.addContribution(contributorId, wishId, amount);

        // The front-end hides the "Contribute" button once funding is complete, so in
        // normal use this only fires the moment a contribution completes the funding.
        // The contribution is already saved either way, so a notification failure
        // here must not undo it.
        notifyIfFundingCompleted(wishId);

        return contributionId;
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
    public BigDecimal getAllContributions(int contributorId) throws SQLException {
        return contributionDAO.getAllContributions(contributorId);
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

    // Notifies every contributor of this wish once its total reaches the item's price.
    // The front-end hides the contribute action once funding completes, so this does
    // not normally run more than once per wish.
    private void notifyIfFundingCompleted(int wishId) {
        try {
            BigDecimal price = contributionDAO.getWishPrice(wishId);
            if (price == null) {
                return;
            }

            BigDecimal total = contributionDAO.getTotalContributions(wishId);
            if (total.compareTo(price) < 0) {
                return;
            }

            for (int contributorId : contributionDAO.getContributorIds(wishId)) {
                notificationService.create(
                        contributorId,
                        wishId,
                        NotificationType.FUNDING_COMPLETED,
                        "Great news! The wish you contributed to is now fully funded.");
            }

        } catch (SQLException e) {
            System.out.println("Could not send funding completed notifications: " + e.getMessage());
        }
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Contribution amount must be greater than zero");
        }
    }
}