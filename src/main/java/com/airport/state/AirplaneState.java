package com.airport.state;

import com.airport.entity.Airplane;
import com.airport.exception.AirportException;
import com.airport.facility.Airport;

public interface AirplaneState {

    void handle(Airport airport, Airplane airplane) throws AirportException;

    String getName();
}
