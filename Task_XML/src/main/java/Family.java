import jakarta.xml.bind.annotation.*;
import java.util.*;

@XmlRootElement(name="people")
@XmlAccessorType(XmlAccessType.NONE)
public class Family {
    @XmlElement(name="person")
    List<Person> people = new ArrayList<>();

    enum Gender { M, F }
    enum Relation { SPOUSE, PARENT, CHILD, SIBLING }

    @XmlAccessorType(XmlAccessType.NONE)
    @XmlType(propOrder={"firstName","lastName","husband","wife","father","mother",
                        "son","daughter","brother","sister"})
    static class Person {
        @XmlID @XmlAttribute String id;
        @XmlAttribute Gender gender;
        @XmlElement String firstName;
        @XmlElement String lastName;
        @XmlElement @XmlIDREF Person husband, wife, father, mother;
        @XmlElement @XmlIDREF List<Person> son = new ArrayList<>(), daughter = new ArrayList<>(),
                brother = new ArrayList<>(), sister = new ArrayList<>();

        final Map<Relation, Set<Person>> links = new EnumMap<>(Relation.class);
        Integer children, siblings;

        Person() { this(true); }

        Person(boolean complete) {
            if (!complete) return;
            for (Relation r : Relation.values()) links.put(r, new LinkedHashSet<>());
        }

        String name() { return firstName + " " + lastName; }

        <T> T merge(String field, T old, T value) {
            if (old != null && value != null && !old.equals(value))
                throw new IllegalArgumentException(id + " " + field + ": " + old + " / " + value);
            return value == null ? old : value;
        }

        void connect(Relation r, Person other) {
            if (other == this) throw new IllegalArgumentException(id + ": ссылка на себя");
            links.get(r).add(other);
            other.links.get(switch (r) {
                case PARENT -> Relation.CHILD;
                case CHILD -> Relation.PARENT;
                default -> r;
            }).add(this);
        }

        void finish() {
            if (gender == null || firstName == null || lastName == null)
                throw new IllegalArgumentException(id + ": неполные данные " + name() + " " + gender);
            merge("children", children, links.get(Relation.CHILD).size());
            merge("siblings", siblings, links.get(Relation.SIBLING).size());
            if (links.get(Relation.SPOUSE).size() > 1)
                throw new IllegalArgumentException(id + ": несколько супругов");
            Set<Person> seen = new HashSet<>();
            links.forEach((role, relatives) -> {
                for (Person p : relatives) {
                    if (!seen.add(p)) throw new IllegalArgumentException(id + ": конфликт связей с " + p.id);
                    boolean male = p.gender == Gender.M;
                    switch (role) {
                        case SPOUSE -> { if (male) husband = p; else wife = p; }
                        case PARENT -> {
                            if (male) father = merge("father", father, p);
                            else mother = merge("mother", mother, p);
                        }
                        case CHILD -> (male ? son : daughter).add(p);
                        case SIBLING -> (male ? brother : sister).add(p);
                    }
                }
            });
        }

        public String toString() { return id; }
    }
}
