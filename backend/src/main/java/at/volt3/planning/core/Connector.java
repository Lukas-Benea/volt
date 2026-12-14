package at.volt3.planning.core;

/** Plug types the planner understands, with the OpenChargeMap connection type ids they map to. */
public enum Connector {
    CCS2(true, 33),
    TYPE2(false, 25, 1036),
    CHADEMO(true, 2),
    CCS1(true, 32),
    TYPE1(false, 1),
    TESLA(true, 27, 30);

    private final boolean dc;
    private final int[] ocmIds;

    Connector(boolean dc, int... ocmIds) {
        this.dc = dc;
        this.ocmIds = ocmIds;
    }

    public boolean isDc() {
        return dc;
    }

    public int[] ocmIds() {
        return ocmIds.clone();
    }

    public static Connector fromOcmId(int id) {
        for (Connector c : values()) {
            for (int ocm : c.ocmIds) {
                if (ocm == id) {
                    return c;
                }
            }
        }
        return null;
    }
}
