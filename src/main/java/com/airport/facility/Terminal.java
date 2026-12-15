package com.airport.facility;

import com.airport.entity.Airplane;
import com.airport.exception.AirportException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;


public class Terminal {

    private static final Logger LOG = LogManager.getLogger(Terminal.class);

    private final int maxCapacity;
    private int currentPassengers;

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition changed = lock.newCondition();

    public Terminal(int maxCapacity, int initialPassengers) {
        this.maxCapacity = maxCapacity;
        this.currentPassengers = initialPassengers;
    }

    public void disembark(Airplane airplane, int count) throws AirportException {
        if (count <= 0) {
            return;
        }
        simulate("disembark", count);

        lock.lock();
        try {
            while (maxCapacity - currentPassengers < count) {
                LOG.info("Airplane {} waiting for terminal space: need {}, free {}",
                        airplane.getId(), count, maxCapacity - currentPassengers);
                changed.await();
            }
            currentPassengers += count;
            airplane.setCurrentPassengers(airplane.getCurrentPassengers() - count);
            LOG.info("Airplane {} disembarked {} passengers. Terminal: {}/{}, on board: {}",
                    airplane.getId(), count, currentPassengers, maxCapacity,
                    airplane.getCurrentPassengers());
            changed.signalAll();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException(
                    "Interrupted during disembark: " + airplane.getId(), e);
        } finally {
            lock.unlock();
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
        simulate("board", count);

        lock.lock();
        try {
            while (currentPassengers < count) {
                LOG.info("Airplane {} waiting for passengers to board: need {}, available {}",
                        airplane.getId(), count, currentPassengers);
                changed.await();
            }
            currentPassengers -= count;
            airplane.setCurrentPassengers(airplane.getCurrentPassengers() + count);
            LOG.info("Airplane {} boarded {} passengers. Terminal: {}/{}, on board: {}",
                    airplane.getId(), count, currentPassengers, maxCapacity,
                    airplane.getCurrentPassengers());
            changed.signalAll();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException(
                    "Interrupted during board: " + airplane.getId(), e);
        } finally {
            lock.unlock();
        }
    }

    private void simulate(String action, int count) throws AirportException {
        try {
            long millis = Math.min(500L * count, 2000L);
            TimeUnit.MILLISECONDS.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException(
                    "Interrupted while simulating " + action + " (count=" + count + ")", e);
        }
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public int getCurrentPassengers() {
        return currentPassengers;
    }
}
