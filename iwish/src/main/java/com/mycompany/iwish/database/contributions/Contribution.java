package com.mycompany.iwish.database.contributions;

import java.math.BigDecimal;

public class Contribution {

    private int contributionId;
    private int contributorId;
    private int wishId;
    private BigDecimal amount;

    public Contribution() {
    }

    public Contribution(int contributionId, int contributorId, int wishId, BigDecimal amount) {
        this.contributionId = contributionId;
        this.contributorId = contributorId;
        this.wishId = wishId;
        this.amount = amount;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

}
