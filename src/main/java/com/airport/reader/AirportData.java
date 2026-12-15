package com.airport.reader;

import java.util.List;

public record AirportData(
        int gatesCount,
        int maxTerminalCapacity,
        int initialTerminalPassengers,
        List<AirplaneData> planes
) {
}
