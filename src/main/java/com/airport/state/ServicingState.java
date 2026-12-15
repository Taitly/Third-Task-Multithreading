package com.airport.state;

import com.airport.entity.Airplane;
import com.airport.exception.AirportException;
import com.airport.resource.Airport;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ServicingState implements AirplaneState {

    private static final Logger LOGGER = LogManager.getLogger(ServicingState.class);

    @Override
    public void handle(Airport airport, Airplane airplane) throws AirportException {
        try {
            if (airplane.getToDisembark() > 0) {
                airport.getTerminal().disembark(airplane, airplane.getToDisembark());
            }
            if (airplane.getToBoard() > 0) {
                airport.getTerminal().board(airplane, airplane.getToBoard());
            }
        } finally {
            airport.releaseGate(airplane, airplane.getCurrentGate());
            LOGGER.info("Airplane {} departing from gate {}", airplane.getId(),
                    airplane.getCurrentGate().id());
            airplane.setCurrentGate(null);
            airplane.setState(new DepartedState());
        }
    }

    @Override
    public String getName() {
        return "SERVICING";
    }
}
