package petriobj.elements;

public class Position extends Element {
    public int markersCount;
    public double cumulativeMarkersCount;
    public boolean counted; // flag used to avoid shared positions being counted multiple times

    public Position(String name, int startingMarkersCount) {
        super(name);
        this.markersCount = startingMarkersCount;
        cumulativeMarkersCount = 0;
        counted = false;
    }

    public Position(String name) {
        this(name, 0);
    }

    @Override
    public void doStatistics(double delta) {
        if (!counted) {
            cumulativeMarkersCount += delta * markersCount;
            counted = true;
        }
    }
}
