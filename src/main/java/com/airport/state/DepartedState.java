package com.airport.state;

import com.airport.entity.Airplane;
import com.airport.facility.Airport;

public class DepartedState implements AirplaneState {

    @Override
    public void handle(Airport airport, Airplane airplane) {
        throw new UnsupportedOperationException(
                "handle() must not be called in DEPARTED state (airplane "
                + airplane.getId() + ")");
    }

    @Override
    public String getName() {
        return "DEPARTED";
    }
}
