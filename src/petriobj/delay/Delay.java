package petriobj.delay;

import java.util.concurrent.ThreadLocalRandom;

public class Delay {
    private final Distribution distribution;
    private final double mean;

    public Delay(Distribution distribution, double mean) {
        if (mean < 0) {
            throw new IllegalArgumentException("Mean should be greater or equal to 0");
        }

        this.distribution = distribution;
        this.mean = mean;
    }

    public double generate() {
        double delay = 0.0;

        switch (distribution) {
            case NONE:
                delay = mean;
                break;
            case EXP:
                delay = -1 * mean * Math.log(1 - ThreadLocalRandom.current().nextDouble());
                break;
        }

        return Math.max(0, delay);
    }
}
