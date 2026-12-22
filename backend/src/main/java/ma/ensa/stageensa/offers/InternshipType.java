package ma.ensa.stageensa.offers;

public enum InternshipType {
    STAGE_INITIATION(1, 2), STAGE_ETE(2, 3), PFE(4, 6);

    private final int minMonths;
    private final int maxMonths;

    InternshipType(int minMonths, int maxMonths) {
        this.minMonths = minMonths;
        this.maxMonths = maxMonths;
    }

    public boolean allows(int months) {
        return months >= minMonths && months <= maxMonths;
    }

    public int minMonths() { return minMonths; }
    public int maxMonths() { return maxMonths; }
}
