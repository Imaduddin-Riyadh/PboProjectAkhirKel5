package pboprojectakhir.model;

/**
 * Siklus status operasional kamar hotel.
 */
public enum StatusKamar {
    KOSONG("Kosong"),
    TERISI("Terisi"),
    PERLU_DIBERSIHKAN("Perlu Dibersihkan"),
    PERBAIKAN("Perbaikan");

    private final String label;

    StatusKamar(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static StatusKamar fromDb(String dbValue) {
        if (dbValue == null || dbValue.isBlank()) {
            return KOSONG;
        }
        String normalized = dbValue.trim();
        for (StatusKamar status : values()) {
            if (status.label.equalsIgnoreCase(normalized) || status.name().equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        return KOSONG;
    }

    @Override
    public String toString() {
        return label;
    }
}
