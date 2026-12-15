package com.airport.resource;

import com.airport.entity.Airplane;
import com.airport.entity.Gate;
import com.airport.exception.AirportException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Airport {

    private static final Logger LOGGER = LogManager.getLogger(Airport.class);
    private static final AtomicReference<Airport> instance = new AtomicReference<>();

    private final Deque<Gate> freeGates;
    private final int maxTerminalCapacity;
    private int currentTerminalPassengers;

    private final ReentrantLock gatesLock = new ReentrantLock(true);
    private final Condition gateAvailable = gatesLock.newCondition();

    private final ReentrantLock terminalLock = new ReentrantLock(true);
    private final Condition terminalChanged = terminalLock.newCondition();

    private Airport(List<Gate> gates, int maxTerminalCapacity, int initialPassengers) {
        this.freeGates = new ArrayDeque<>(gates);
        this.maxTerminalCapacity = maxTerminalCapacity;
        this.currentTerminalPassengers = initialPassengers;
    }

    public static Airport initialize(List<Gate> gates,
                                     int maxTerminalCapacity,
                                     int initialTerminalPassengers) {
        Airport airport = new Airport(gates, maxTerminalCapacity, initialTerminalPassengers);
        if (!instance.compareAndSet(null, airport)) {
            throw new IllegalStateException("Airport is already initialized");
        }
        LOGGER.info("Airport initialized: gates={}, terminalCapacity={}, initialPassengers={}",
                gates.size(), maxTerminalCapacity, initialTerminalPassengers);
        return airport;
    }

    public static Airport getInstance() {
        Airport airport = instance.get();
        if (airport == null) {
            throw new IllegalStateException("Airport is not initialized");
        }
        return airport;
    }

    public Gate acquireGate(Airplane airplane) throws AirportException {
        gatesLock.lock();
        try {
            while (freeGates.isEmpty()) {
                LOGGER.info("Airplane {} waiting for a free gate", airplane.getId());
                gateAvailable.await();
            }
            Gate gate = freeGates.pollFirst();
            LOGGER.info("Airplane {} acquired gate {}", airplane.getId(), gate.id());
            return gate;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException(
                    "Interrupted while waiting for gate: " + airplane.getId(), e);
        } finally {
            gatesLock.unlock();
        }
    }

    public void releaseGate(Airplane airplane, Gate gate) {
        if (gate == null) {
            return;
        }
        gatesLock.lock();
        try {
            freeGates.addLast(gate);
            LOGGER.info("Airplane {} released gate {}", airplane.getId(), gate.id());
            gateAvailable.signalAll();
        } finally {
            gatesLock.unlock();
        }
    }

    public void disembark(Airplane airplane, int count) throws AirportException {
        if (count <= 0) {
            return;
        }
        simulateOperation("disembark", count);

        terminalLock.lock();
        try {
            while (maxTerminalCapacity - currentTerminalPassengers < count) {
                LOGGER.info("Airplane {} waiting for terminal space: need {}, free {}",
                        airplane.getId(), count,
                        maxTerminalCapacity - currentTerminalPassengers);
                terminalChanged.await();
            }
            currentTerminalPassengers += count;
            airplane.setCurrentPassengers(airplane.getCurrentPassengers() - count);
            LOGGER.info("Airplane {} disembarked {} passengers. Terminal: {}/{}, on board: {}",
                    airplane.getId(), count,
                    currentTerminalPassengers, maxTerminalCapacity,
                    airplane.getCurrentPassengers());
            terminalChanged.signalAll();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException(
                    "Interrupted during disembark: " + airplane.getId(), e);
        } finally {
            terminalLock.unlock();
        }
    }

    public void board(Airplane airplane, int count) throws AirportException {
        if (count <= 0) {
            return;
        }
        if (airplane.getCurrentPassengers() + count > airplane.getMaxCapacity()) {
            throw new AirportException(String.format(
                    "Boarding %d passengers onto airplane %s would exceed capacity %d (currently %d on board)",
                    count, airplane.getId(), airplane.getMaxCapacity(),
                    airplane.getCurrentPassengers()));
        }
        simulateOperation("board", count);

        terminalLock.lock();
        try {
            while (currentTerminalPassengers < count) {
                LOGGER.info("Airplane {} waiting for passengers to board: need {}, available {}",
                        airplane.getId(), count, currentTerminalPassengers);
                terminalChanged.await();
            }
            currentTerminalPassengers -= count;
            airplane.setCurrentPassengers(airplane.getCurrentPassengers() + count);
            LOGGER.info("Airplane {} boarded {} passengers. Terminal: {}/{}, on board: {}",
                    airplane.getId(), count,
                    currentTerminalPassengers, maxTerminalCapacity,
                    airplane.getCurrentPassengers());
            terminalChanged.signalAll();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException(
                    "Interrupted during board: " + airplane.getId(), e);
        } finally {
            terminalLock.unlock();
        }
    }

    private void simulateOperation(String action, int count) throws AirportException {
        try {
            long millis = Math.min(500L * count, 2000L);
            TimeUnit.MILLISECONDS.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException(
                    "Interrupted while simulating " + action + " (count=" + count + ")", e);
        }
    }

    public int getMaxTerminalCapacity() {
        return maxTerminalCapacity;
    }

    public int getCurrentTerminalPassengers() {
        return currentTerminalPassengers;
    }
}
