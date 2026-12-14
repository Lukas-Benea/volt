package at.volt3.planning.core;

public record PlannedStop(
        CandidateStation candidate,
        int arriveSocPct,
        int departSocPct,
        double chargeSeconds,
        double energyAddedKwh) {}
