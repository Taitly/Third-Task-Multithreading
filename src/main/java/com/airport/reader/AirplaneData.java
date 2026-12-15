package com.airport.reader;

public record AirplaneData(
        String id,
        int maxCapacity,
        int currentPassengers,
        int toDisembark,
        int toBoard
) {
}
