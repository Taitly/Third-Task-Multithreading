package com.airport.entity;

import com.airport.exception.AirportException;
import com.airport.facility.Airport;
import com.airport.state.AirplaneState;
import com.airport.state.ArrivingState;
import com.airport.state.DepartedState;

import java.util.concurrent.Callable;

public class Airplane implements Callable<String> {

    private final String id;
    private final int maxCapacity;
    private int currentPassengers;
    private final int toDisembark;
    private final int toBoard;

    private AirplaneState state;
    private Gate currentGate;

    public Airplane(String id,
                    int maxCapacity,
                    int currentPassengers,
                    int toDisembark,
                    int toBoard) {
        this.id = id;
        this.maxCapacity = maxCapacity;
        this.currentPassengers = currentPassengers;
        this.toDisembark = toDisembark;
        this.toBoard = toBoard;
        this.state = new ArrivingState();
    }

    @Override
    public String call() throws AirportException {
        while (!(state instanceof DepartedState)) {
            state.handle(Airport.getInstance(), this);
        }
        return "Airplane " + id + " successfully served";
    }

    public String getId() { return id; }
    public int getMaxCapacity() { return maxCapacity; }
    public int getCurrentPassengers() { return currentPassengers; }
    public void setCurrentPassengers(int currentPassengers) { this.currentPassengers = currentPassengers; }
    public int getToDisembark() { return toDisembark; }
    public int getToBoard() { return toBoard; }
    public void setState(AirplaneState state) { this.state = state; }
    public Gate getCurrentGate() { return currentGate; }
    public void setCurrentGate(Gate currentGate) { this.currentGate = currentGate; }

    @Override
    public String toString() { return "Airplane{" + id + '}'; }
}
