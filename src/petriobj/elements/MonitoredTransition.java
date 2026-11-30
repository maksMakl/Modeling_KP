package petriobj.elements;

import petriobj.delay.Delay;
import java.util.ArrayList;

public class MonitoredTransition extends Transition {
    public ArrayList<Double> timeSamples;
    public ArrayList<Double> loadSamples;
    private double tCurr;
    private final double samplingInterval;
    private double nextSampleTime;

    public MonitoredTransition(String name, Delay delay, double actProba, Arc[] arcsIn, Arc[] arcsOut,
                               double samplingInterval) {
        super(name, delay, actProba, arcsIn, arcsOut);
        this.tCurr = 0.0;
        this.samplingInterval = samplingInterval;

        timeSamples = new ArrayList<>();
        loadSamples = new ArrayList<>();
        nextSampleTime = 0.0 + samplingInterval;
    }

    @Override
    public void doStatistics(double delta) {
        super.doStatistics(delta);

        tCurr += delta;
        if (tCurr > nextSampleTime) {
            timeSamples.add(tCurr);
            loadSamples.add(cumulativeLoad / tCurr);

            while (nextSampleTime <= tCurr) {
                nextSampleTime += samplingInterval;
            }
        }
    }
}
