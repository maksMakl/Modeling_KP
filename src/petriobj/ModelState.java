package petriobj;

import java.io.*;
import java.util.*;

public class ModelState {
    public final Map<String, Integer> positionMarkers = new LinkedHashMap<>();
    public final Map<String, List<Double>> transitionRemainingTimes = new LinkedHashMap<>();

    public void saveToFile(String filepath) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filepath))) {
            for (var entry : positionMarkers.entrySet()) {
                writer.write("POS\t" + entry.getKey() + "\t" + entry.getValue() + "\n");
            }
            for (var entry : transitionRemainingTimes.entrySet()) {
                writer.write("TRANS\t" + entry.getKey());
                for (double remaining : entry.getValue()) {
                    writer.write("\t" + remaining);
                }
                writer.write("\n");
            }
        }
    }

    public static ModelState loadFromFile(String filepath) throws IOException {
        ModelState state = new ModelState();
        try (BufferedReader reader = new BufferedReader(new FileReader(filepath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] parts = line.split("\t");
                if ("POS".equals(parts[0])) {
                    state.positionMarkers.put(parts[1], Integer.parseInt(parts[2]));
                } else if ("TRANS".equals(parts[0])) {
                    List<Double> times = new ArrayList<>();
                    for (int i = 2; i < parts.length; i++) {
                        times.add(Double.parseDouble(parts[i]));
                    }
                    state.transitionRemainingTimes.put(parts[1], times);
                }
            }
        }
        return state;
    }
}