package com.airport.state;

import com.airport.entity.Airplane;
import com.airport.entity.Gate;
import com.airport.exception.AirportException;
import com.airport.resource.Airport;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ArrivingState implements AirplaneState {

    private static final Logger LOGGER = LogManager.getLogger(ArrivingState.class);

    @Override
    public void handle(Airport airport, Airplane airplane) throws AirportException {
        LOGGER.info("Airplane {} arrived at airport", airplane.getId());
        Gate gate = airport.acquireGate(airplane);
        airplane.setCurrentGate(gate);
        airplane.setState(new ServicingState());
    }

    @Override
    public String getName() {
        return "ARRIVING";
    }
}
