package petriobj;

import petriobj.elements.Arc;
import petriobj.elements.Position;
import petriobj.elements.Transition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class PetriObject {
    public final Position[] positions;
    public final Transition[] transitions;
    private final Arc[] arcs;
    public final int priority;
    public final String name;
    public double tNext;

    // All sets of transitions that share one or more positions (thus could potentially have conflicts)
    private final ArrayList<Set<Transition>> potentialConflicts;

    public PetriObject(String name, Position[] positions, Transition[] transitions, Arc[] arcs, int priority) {
        this.name = name;
        this.positions = positions;
        this.transitions = transitions;
        this.priority = priority;
        this.arcs = arcs;

        this.potentialConflicts = precalculatePotentialConflicts();
        this.tNext = 0.0;
    }

    public void actOut(double tCurr) {
        for (Transition transition : transitions) {
            if (transition.getTNext() == tCurr) {
                transition.actOut(tCurr);
            }
        }
    }

    public void actIn(double tCurr) {
        Set<Transition> activeTransitions = new HashSet<>(); // Переходи для яких виконана умова входу

        for (Transition transition : transitions) {
            if (transition.isActive()) {
                activeTransitions.add(transition);
            }
        }
        while(!activeTransitions.isEmpty()) {
            Transition winner = solveConflict(activeTransitions);
            if (winner == null) { // there are no conflicts
                for (Transition transition : activeTransitions) {
                    transition.actIn(tCurr);
                }
            }
            else {
                winner.actIn(tCurr);
            }

            activeTransitions.clear();
            for (Transition transition : transitions) {
                if (transition.isActive()) {
                    activeTransitions.add(transition);
                }
            }
        }

        // Find tNext
        tNext = Double.MAX_VALUE;
        for (Transition transition : transitions) {
            if (transition.getTNext() < tNext) {
                tNext = transition.getTNext();
            }
        }
    }

    private Transition solveConflict(Set<Transition> activeTransitions) {
        // Check for conflicts
        Transition[] conflict = {};
        for (Set<Transition> potentialConflict : potentialConflicts) {
            Set<Transition> intersection = new HashSet<>(activeTransitions);
            intersection.retainAll(potentialConflict);
            if (intersection.size() > 1) {
                conflict = intersection.toArray(new Transition[0]);
                break;
            }
        }

        // No conflicts
        if (conflict.length == 0) {
            return null;
        }

        // --- Solve conflict ---
        // Normalize probas
        double probasSum = 0.0;
        for (int i = 0; i < conflict.length; i++) {
            probasSum += conflict[i].actProba;
        }

        // Pick winner
        double randNum = ThreadLocalRandom.current().nextDouble() * probasSum;
        double cumulativeProba = 0.0;
        Transition winner = null;
        for (int i = 0; i < conflict.length - 1; i++) {
            cumulativeProba += conflict[i].actProba;
            if (randNum < cumulativeProba)  {
                winner = conflict[i];
                break;
            }
        }

        return winner == null ? conflict[conflict.length-1] : winner;
    }

    private ArrayList<Set<Transition>> precalculatePotentialConflicts() {
        ArrayList<Set<Transition>> potentialConflicts = new ArrayList<>();

        for (Position position : positions) {
            Set<Transition> potentiallyConflictingTransitions = new HashSet<>();
            for (Arc arc : arcs) {
                if (!arc.isInformational && arc.from == position) {
                    potentiallyConflictingTransitions.add((Transition) arc.to);
                }
            }
            if (potentiallyConflictingTransitions.size() > 1) {
                potentialConflicts.add(potentiallyConflictingTransitions);
            }
        }

        return potentialConflicts;
    }

    public void doStatistics(double delta) {
        for (Transition transition : transitions) {
            transition.doStatistics(delta);
        }
        for (Position position : positions) {
            position.doStatistics(delta);
        }
    }
}