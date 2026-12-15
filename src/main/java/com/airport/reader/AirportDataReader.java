package com.airport.reader;

import com.airport.exception.AirportException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class AirportDataReader {

    private static final String DEFAULT_PATH = "data/airport_data.txt";

    private AirportDataReader() {
    }

    public static AirportData read() throws AirportException {
        return read(DEFAULT_PATH);
    }

    public static AirportData read(String path) throws AirportException {
        Path file = Paths.get(path);
        List<String> lines;
        try {
            lines = Files.readAllLines(file);
        } catch (IOException e) {
            throw new AirportException("Failed to read data file: " + path, e);
        }

        int gates = -1;
        int capacity = -1;
        int initial = -1;
        List<AirplaneData> planes = new ArrayList<>();

        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                throw new AirportException("Invalid line: " + line);
            }
            String key = line.substring(0, eq).strip();
            String value = line.substring(eq + 1).strip();

            switch (key) {
                case "gates" -> gates = Integer.parseInt(value);
                case "terminalCapacity" -> capacity = Integer.parseInt(value);
                case "initialTerminalPassengers" -> initial = Integer.parseInt(value);
                case "plane" -> planes.add(parsePlane(value));
                default -> throw new AirportException("Unknown key: " + key);
            }
        }

        return new AirportData(gates, capacity, initial, planes);
    }

    private static AirplaneData parsePlane(String value) throws AirportException {
        String[] parts = value.split(",");
        if (parts.length != 5) {
            throw new AirportException("Invalid plane definition: " + value);
        }
        try {
            return new AirplaneData(
                    parts[0].strip(),
                    Integer.parseInt(parts[1].strip()),
                    Integer.parseInt(parts[2].strip()),
                    Integer.parseInt(parts[3].strip()),
                    Integer.parseInt(parts[4].strip())
            );
        } catch (NumberFormatException e) {
            throw new AirportException("Invalid number in plane definition: " + value, e);
        }
    }
}
