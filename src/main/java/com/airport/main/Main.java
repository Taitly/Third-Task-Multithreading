package com.airport.main;

import com.airport.entity.Airplane;
import com.airport.entity.Gate;
import com.airport.exception.AirportException;
import com.airport.reader.AirportData;
import com.airport.reader.AirportDataReader;
import com.airport.reader.AirplaneData;
import com.airport.facility.Airport;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Main {

    private static final Logger LOGGER = LogManager.getLogger(Main.class);

    public static void main(String[] args) {
        try {
            run();
        } catch (AirportException e) {
            LOGGER.error("Application failed", e);
            System.exit(1);
        }
    }

    private static void run() throws AirportException {
        AirportData data = AirportDataReader.read();

        List<Gate> gates = new ArrayList<>();
        for (int i = 1; i <= data.gatesCount(); i++) {
            gates.add(new Gate(i));
        }

        Airport airport = Airport.initialize(
                gates,
                data.maxTerminalCapacity(),
                data.initialTerminalPassengers());

        List<Airplane> planes = new ArrayList<>();
        for (AirplaneData pd : data.planes()) {
            planes.add(new Airplane(
                    pd.id(),
                    pd.maxCapacity(),
                    pd.currentPassengers(),
                    pd.toDisembark(),
                    pd.toBoard()));
        }

        List<Callable<String>> callables = new ArrayList<>(planes);
        ExecutorService executor = Executors.newFixedThreadPool(planes.size());

        try {
            List<Future<String>> futures = executor.invokeAll(callables);
            for (Future<String> f : futures) {
                try {
                    LOGGER.info(f.get());
                } catch (ExecutionException ex) {
                    LOGGER.error("Task failed", ex.getCause());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AirportException("Main thread interrupted", e);
        } finally {
            executor.shutdown();
        }

        LOGGER.info("All planes served. Final terminal passengers: {}/{}",
                airport.getCurrentTerminalPassengers(),
                airport.getMaxTerminalCapacity());
    }
}
