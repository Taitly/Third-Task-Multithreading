package com.airport.facility;

import com.airport.entity.Airplane;
import com.airport.entity.Gate;
import com.airport.exception.AirportException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Airport {

    private static final Logger LOGGER = LogManager.getLogger(Airport.class);
    private static final AtomicReference<Airport> instance = new AtomicReference<>();

    private final Deque<Gate> freeGates;
    private final Terminal terminal;

    private final ReentrantLock gatesLock = new ReentrantLock(true);
    private final Condition gateAvailable = gatesLock.newCondition();

    private Airport(List<Gate> gates, Terminal terminal) {
        this.freeGates = new ArrayDeque<>(gates);
        this.terminal = terminal;
    }

    public static Airport initialize(List<Gate> gates,
                                     int maxTerminalCapacity,
                                     int initialTerminalPassengers) {
        Airport airport = new Airport(
                gates,
                new Terminal(maxTerminalCapacity, initialTerminalPassengers));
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

    public Terminal getTerminal() {
        return terminal;
    }

    public int getMaxTerminalCapacity() {
        return terminal.getMaxCapacity();
    }

    public int getCurrentTerminalPassengers() {
        return terminal.getCurrentPassengers();
    }
}
