package com.github.codealpha;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * File-based persistence for reservations using JSON (Gson).
 * Guarantees changes survive application restarts.
 *
 * <p>The data directory can be customized via the constructor, which lets unit
 * tests use a temporary directory for isolation.</p>
 */
public class HotelRepository {

    private String dataDir = "data";
    private String reservationsFile;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Type reservationListType = new TypeToken<List<Reservation>>() {}.getType();

    public HotelRepository() {
        this("data");
    }

    public HotelRepository(String dataDir) {
        this.dataDir = dataDir;
        this.reservationsFile = dataDir + "/reservations.json";
        ensureDataDir();
    }

    private void ensureDataDir() {
        try {
            Files.createDirectories(Paths.get(dataDir));
        } catch (IOException e) {
            System.err.println("Could not create data directory: " + e.getMessage());
        }
    }

    /**
     * Load all reservations from the JSON file. Returns empty list if file missing.
     */
    public List<Reservation> loadReservations() {
        Path path = Paths.get(reservationsFile);
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        try (BufferedReader br = Files.newBufferedReader(path)) {
            List<Reservation> list = gson.fromJson(br, reservationListType);
            return list == null ? new ArrayList<>() : list;
        } catch (IOException e) {
            System.err.println("Could not load reservations: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Save all reservations to the JSON file (atomic-ish via temp file).
     */
    public void saveReservations(List<Reservation> reservations) {
        ensureDataDir();
        Path path = Paths.get(reservationsFile);
        Path temp = Paths.get(reservationsFile + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temp)) {
            gson.toJson(reservations, reservationListType, writer);
        } catch (IOException e) {
            System.err.println("Could not save reservations: " + e.getMessage());
            return;
        }
        try {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                System.err.println("Could not finalize reservation save: " + ex.getMessage());
            }
        }
    }
}
