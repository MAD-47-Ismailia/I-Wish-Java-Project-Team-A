package com.mycompany.iwish.database.contributions;

import java.time.LocalDateTime;

public class Contribution {

    private int contributionId;
    private int contributorId;
    private int wishId;
    private double amount;
    private LocalDateTime contributedAt;

    public Contribution() {
    }

    public Contribution(int contributionId, int contributorId, int wishId,
            double amount, LocalDateTime contributedAt) {
        this.contributionId = contributionId;
        this.contributorId = contributorId;
        this.wishId = wishId;
        this.amount = amount;
        this.contributedAt = contributedAt;
    }

    public int getContributionId() {
        return contributionId;
    }

    public void setContributionId(int contributionId) {
        this.contributionId = contributionId;
    }

    public int getContributorId() {
        return contributorId;
    }

    public void setContributorId(int contributorId) {
        this.contributorId = contributorId;
    }

    public int getWishId() {
        return wishId;
    }

    public void setWishId(int wishId) {
        this.wishId = wishId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public LocalDateTime getContributedAt() {
        return contributedAt;
    }

    public void setContributedAt(LocalDateTime contributedAt) {
        this.contributedAt = contributedAt;
    }
}
