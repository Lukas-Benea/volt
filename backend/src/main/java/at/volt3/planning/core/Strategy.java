package at.volt3.planning.core;

public enum Strategy {
    /** Charge higher, stop as rarely as possible. Ties are broken by total time. */
    FEWEST_STOPS,
    /**
     * Short stops in the fast part of the charging curve, minimising door-to-door time without
     * charging above the user's charge target. Fewest stops may still arrive earlier when skipping a
     * stop saves more than the slow charging above the target costs; the service marks the faster one.
     */
    EARLIEST_ARRIVAL
}
