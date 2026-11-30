package petriobj;

import petriobj.elements.Position;
import petriobj.elements.Transition;
import petriobj.elements.MonitoredTransition;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class Model {
    private final PetriObject[] petriObjects;
    private final double tMod;

    public Model(PetriObject[] petriObjects, double tMod) {
        this.petriObjects = petriObjects;
        this.tMod = tMod;

        // Ensure that Petri-objects with higher priority will be called first in imitation loop
        Arrays.sort(petriObjects, Comparator.comparingInt((PetriObject o) -> o.priority).reversed());
    }

    public void run() {
        double tCurr = 0.0;

        while (tCurr < tMod) {
            // Вихід
            for (PetriObject petriObject : petriObjects) {
                if (petriObject.tNext == tCurr) {
                    petriObject.actOut(tCurr);
                }
            }

            // Вхід
            for (PetriObject petriObject : petriObjects) {
                petriObject.actIn(tCurr);
            }

            double tNext = Double.MAX_VALUE;
            for (PetriObject petriObject : petriObjects) {
                if (petriObject.tNext < tNext) {
                    tNext = petriObject.tNext;
                }
            }

            for (PetriObject petriObject : petriObjects) {
                petriObject.doStatistics(Math.min(tNext, tMod) - tCurr);
            }
            for (PetriObject petriObject : petriObjects) {
                for (Position position : petriObject.positions) {
                    position.counted = false;
                }
            }

            tCurr = tNext;
        }

    }

    public void printResults() {
        for (PetriObject petriObject : petriObjects) {
            System.out.println("\n\nПетрі-об'єкт \"" + petriObject.name + '\"');

            for (Position position : petriObject.positions) {
                System.out.println("\tПозиція \"" + position.name + '\"');
                System.out.println("\t\tКінцеве маркірування: " + position.markersCount);
                System.out.println("\t\tСереднє маркірування: " + position.cumulativeMarkersCount / tMod);
            }
            System.out.print('\n');

            for (Transition transition : petriObject.transitions) {
                System.out.println("\tПерехід \"" + transition.name + '\"');
                System.out.println("\t\tСереднє навантаження: " + transition.cumulativeLoad / tMod);
            }
        }
    }

    public void saveStats(String filepath) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filepath))) {
            writer.write("object,transition,time,avg_load\n");
            for (PetriObject po : petriObjects) {
                for (Transition t : po.transitions) {
                    if (t instanceof MonitoredTransition sampled) {
                        for (int i = 0; i < sampled.timeSamples.size(); i++) {
                            writer.write(po.name + "," + t.name + ","
                                    + sampled.timeSamples.get(i) + ","
                                    + sampled.loadSamples.get(i) + "\n");
                        }
                    }
                }
            }
        }
    }

    public ModelState captureState() {
        ModelState state = new ModelState();
        for (PetriObject po : petriObjects) {
            for (Position pos : po.positions) {
                state.positionMarkers.put(po.name + "." + pos.name, pos.markersCount);
            }
            for (Transition t : po.transitions) {
                List<Double> remaining = new ArrayList<>();
                for (double scheduledTime : t.getScheduledTimes()) {
                    // Convert absolute timestamp into remaining delay at the end of tMod
                    remaining.add(Math.max(0.0, scheduledTime - tMod));
                }
                state.transitionRemainingTimes.put(po.name + "." + t.name, remaining);
            }
        }
        return state;
    }

    public void applyState(ModelState state) {
        for (PetriObject po : petriObjects) {
            for (Position pos : po.positions) {
                String key = po.name + "." + pos.name;
                Integer markers = state.positionMarkers.get(key);
                if (markers == null) {
                    throw new IllegalArgumentException("Missing state for position: " + pos.name);
                }
                pos.markersCount = markers;
            }

            double minTNext = Double.MAX_VALUE;
            for (Transition t : po.transitions) {
                String key = po.name + "." + t.name;
                List<Double> remaining = state.transitionRemainingTimes.get(key);
                if (remaining == null) {
                    throw new IllegalArgumentException("Missing state for transition: " + key);
                }
                t.setScheduledTimes(remaining);
                if (t.getTNext() < minTNext) {
                    minTNext = t.getTNext();
                }
            }
            po.tNext = minTNext;
        }
    }
}
