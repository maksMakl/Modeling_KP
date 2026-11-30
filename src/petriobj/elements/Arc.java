package petriobj.elements;

public class Arc {
    public final Element from;
    public final Element to;
    public final int weight;
    public final boolean isInformational;

    public Arc(Element from, Element to, int weight, boolean isInformational) {
        if (from instanceof Position && to instanceof Position
                || from instanceof Transition && to instanceof Transition) {
            throw new IllegalArgumentException("Arc can't connect elements of the same type");
        }
        if (weight <= 0) {
            throw new IllegalArgumentException("Weight should be a positive integer");
        }

        this.from = from;
        this.to = to;
        this.weight = weight;
        this.isInformational = isInformational;
    }

    public Arc(Element from, Element to, int weight) {
        this(from, to, weight, false);
    }
}
