package petriobj.elements;

import petriobj.delay.Delay;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

public class Transition extends Element {
    private final Delay delay;
    private final Arc[] arcsIn, arcsOut;
    private final PriorityQueue<Double> tNext;
    public final double actProba;
    public double cumulativeLoad;

    public Transition(String name, Delay delay, double actProba, Arc[] arcsIn, Arc[] arcsOut)
    {
        super(name);

        if (actProba <= 0 || 1 < actProba) {
            throw new IllegalArgumentException("Activation probability should be between 0 and 1");
        }

        this.delay = delay;
        this.actProba = actProba;
        this.arcsIn = arcsIn;
        this.arcsOut = arcsOut;

        this.tNext = new PriorityQueue<>();
        tNext.add(Double.MAX_VALUE);
        cumulativeLoad = 0.0;
    }

    public void actIn(double tCurr) {
        for (Arc arc : arcsIn) {
            if (!arc.isInformational) {
                Position positionIn = (Position) arc.from;
                positionIn.markersCount -= arc.weight;
            }
        }
        tNext.add(tCurr + delay.generate());
    }

    public void actOut(double tCurr) {
        while (tCurr == tNext.peek()) {
            tNext.poll();
            for (Arc arc : arcsOut) {
                Position positionOut = (Position) arc.to;
                positionOut.markersCount += arc.weight;
            }
        }
    }

    public boolean isActive() {
        for (Arc arc : arcsIn) {
            Position positionIn = (Position) arc.from;
            if (arc.weight > positionIn.markersCount) {
                return false;
            }
        }
        return true;
    }

    public double getTNext() {
        return tNext.peek();
    }

    @Override
    public void doStatistics(double delta) {
        cumulativeLoad += delta * (tNext.size() - 1);
    }

    public List<Double> getScheduledTimes() {
        List<Double> times = new ArrayList<>();
        for (Double t : tNext) {
            if (t < Double.MAX_VALUE) {
                times.add(t);
            }
        }
        return times;
    }

    public void setScheduledTimes(List<Double> times) {
        tNext.clear();
        tNext.add(Double.MAX_VALUE);
        tNext.addAll(times);
    }
}
