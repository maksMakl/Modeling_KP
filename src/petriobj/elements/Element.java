package petriobj.elements;

public abstract class Element {
    public final String name;

    public Element(String name) {
        this.name = name;
    }

    public void doStatistics(double delta) {}
}
