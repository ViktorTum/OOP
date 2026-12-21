import javax.xml.stream.*;
import java.io.InputStream;
import java.util.*;

class ReaderXml extends Family {
    record Link(Relation role, Gender gender, String target) {}
    static class Fragment {
        Person data = new Person(false);
        List<Link> links = new ArrayList<>();
        void field(String key, String raw) {
            String v = raw.strip().replaceAll("\\s+", " ");
            if (v.isEmpty() || Set.of("NONE","UNKNOWN","N/A").contains(v.toUpperCase(Locale.ROOT))) return;
            Person p = data;
            switch (key.toLowerCase(Locale.ROOT).replaceAll("[-_]","")) {
                case "id" -> p.id = p.merge(key,p.id,v);
                case "name","fullname" -> {
                    String[] parts = v.split(" ",2);
                    if (parts.length != 2) throw new IllegalArgumentException("Имя: " + v);
                    field("first",parts[0]);
                    field("last",parts[1]);
                }
                case "first","firstname","givenname" -> p.firstName = p.merge(key,p.firstName,v);
                case "last","lastname","surname","family","familyname" -> p.lastName = p.merge(key,p.lastName,v);
                case "gender","sex" -> p.gender = p.merge(key,p.gender,switch(v.toLowerCase(Locale.ROOT)) {
                    case "m","male" -> Gender.M;
                    case "f","female" -> Gender.F;
                    default -> throw new IllegalArgumentException("Пол: " + v);
                });
                case "childrennumber","childrencount" -> p.children = p.merge(key,p.children,Integer.valueOf(v));
                case "siblingsnumber","siblingscount" -> p.siblings = p.merge(key,p.siblings,Integer.valueOf(v));
                case "children","siblings","parents" -> {
                    for (String id : v.split("[, ]+")) field(switch(key) {
                        case "children" -> "child";
                        case "parents" -> "parent";
                        default -> "sibling";
                    }, id);
                }
                case "wife" -> links.add(new Link(Relation.SPOUSE,Gender.F,v));
                case "husband" -> links.add(new Link(Relation.SPOUSE,Gender.M,v));
                case "spouse","spouce" -> links.add(new Link(Relation.SPOUSE,null,v));
                case "father" -> links.add(new Link(Relation.PARENT,Gender.M,v));
                case "mother" -> links.add(new Link(Relation.PARENT,Gender.F,v));
                case "parent" -> links.add(new Link(Relation.PARENT,null,v));
                case "son" -> links.add(new Link(Relation.CHILD,Gender.M,v));
                case "daughter" -> links.add(new Link(Relation.CHILD,Gender.F,v));
                case "child" -> links.add(new Link(Relation.CHILD,null,v));
                case "brother" -> links.add(new Link(Relation.SIBLING,Gender.M,v));
                case "sister" -> links.add(new Link(Relation.SIBLING,Gender.F,v));
                case "sibling" -> links.add(new Link(Relation.SIBLING,null,v));
                default -> throw new IllegalArgumentException("Неизвестное поле: " + key);
            }
        }
    }

    private final Map<String,Person> ids = new LinkedHashMap<>();
    private final Map<String,List<Person>> names = new HashMap<>();
    private final List<Fragment> records = new ArrayList<>();

    Family read(InputStream input) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD,false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES,false);
        XMLStreamReader xml = factory.createXMLStreamReader(input);
        Fragment current = null;
        Integer count = null;
        StringBuilder text = new StringBuilder();
        while (xml.hasNext()) {
            switch (xml.next()) {
                case XMLStreamConstants.START_ELEMENT -> {
                    String tag = xml.getLocalName();
                    text.setLength(0);
                    if (tag.equals("people") && xml.getAttributeValue(null,"count") != null)
                        count = Integer.valueOf(xml.getAttributeValue(null,"count"));
                    if (tag.equals("person")) current = new Fragment();
                    if (current != null) for (int i=0; i<xml.getAttributeCount(); i++)
                        current.field(tag.equals("person") ? xml.getAttributeLocalName(i) : tag,
                                      xml.getAttributeValue(i));
                }
                case XMLStreamConstants.CHARACTERS, XMLStreamConstants.CDATA -> text.append(xml.getText());
                case XMLStreamConstants.END_ELEMENT -> {
                    String tag = xml.getLocalName();
                    if (tag.equals("person")) {
                        records.add(current);
                        Person p = current.data;
                        if (p.id != null) {
                            Person dest = ids.computeIfAbsent(p.id, k -> new Person());
                            dest.id = p.id;
                            dest.firstName = dest.merge("first",dest.firstName,p.firstName);
                            dest.lastName = dest.merge("last",dest.lastName,p.lastName);
                        }
                        current = null;
                    } else if (current != null) current.field(tag,text.toString());
                    text.setLength(0);
                }
            }
        }
        xml.close();
        people.addAll(ids.values());
        if (people.isEmpty() || count != null && count != people.size())
            throw new IllegalArgumentException("people count: " + count + ", получено " + people.size());
        for (Person p : people) names.computeIfAbsent(p.name(), k -> new ArrayList<>()).add(p);
        // Сначала устанавливаем однозначные связи, затем разбираем полных тёзок.
        List<Fragment> pending = new ArrayList<>();
        for (Fragment f : records) {
            List<Person> options = candidates(f.data.id == null ? f.data.name() : f.data.id);
            if (options.size() == 1) apply(options.get(0),f);
            else pending.add(f);
        }
        records.clear();
        boolean changed;
        do {
            changed = false;
            for (Person p : people) {
                for (Person q : p.links.get(Relation.SPOUSE)) opposite(p,q);
                var parents = List.copyOf(p.links.get(Relation.PARENT));
                if (parents.size()==2) opposite(parents.get(0),parents.get(1));
            }
            for (var it = pending.iterator(); it.hasNext();) {
                Fragment f = it.next();
                Person d = f.data;
                List<Person> options = candidates(d.name()).stream().filter(p ->
                    compatible(p.gender,d.gender) && compatible(p.children,d.children)
                    && compatible(p.siblings,d.siblings)).toList();
                Person match = best(options,f.links);
                if (match != null) {
                    apply(match,f);
                    it.remove();
                    changed = true;
                }
            }
            for (var it = ambiguous.iterator(); it.hasNext();) {
                var entry = it.next();
                Person p = entry.getKey();
                Link l = entry.getValue();
                List<Person> options = candidates(l.target).stream().filter(q ->
                    compatible(q.gender,l.gender)).toList();
                Person match = best(options,List.of(new Link(inverse(l.role),null,p.id)));
                if (match != null) {
                    connect(p,l,match);
                    it.remove();
                    changed = true;
                }
            }
        } while (changed);
        if (!ambiguous.isEmpty())
            throw new IllegalArgumentException("Неоднозначная связь: " + ambiguous.get(0));
        // Фрагмент без ID можно пропустить, только если он не добавляет новых фактов.
        for (Fragment f : pending) {
            Person d = f.data;
            boolean duplicate = candidates(d.name()).stream().anyMatch(p ->
                compatible(d.gender,p.gender)
                && compatible(d.children,p.links.get(Relation.CHILD).size())
                && compatible(d.siblings,p.links.get(Relation.SIBLING).size())
                && f.links.stream().allMatch(l -> p.links.get(l.role).stream().anyMatch(q ->
                    candidates(l.target).contains(q) && compatible(l.gender,q.gender))));
            if (!duplicate) throw new IllegalArgumentException("Неоднозначная запись: " + d.name());
        }
        people.forEach(Person::finish);
        return this;
    }

    private static boolean compatible(Object a,Object b) {
        return a == null || b == null || a.equals(b);
    }

    private Relation inverse(Relation r) {
        return switch(r) {
            case CHILD -> Relation.PARENT;
            case PARENT -> Relation.CHILD;
            default -> r;
        };
    }

    // Прямая связь весит больше, чем общие родственники. При равенстве ждём новых данных.
    private Person best(List<Person> options, List<Link> links) {
        int max = -1;
        Person result = null;
        outer: for (Person p : options) {
            int score = 0;
            for (Link l : links) {
                List<Person> targets = candidates(l.target);
                if (targets.size()!=1) continue;
                Person q = targets.get(0);
                if (q == p) continue outer;
                Set<Person> known = p.links.get(l.role);
                if (known.contains(q)) { score += 10; continue; }
                if (l.role == Relation.SPOUSE && (!known.isEmpty() || p.gender != null && p.gender == q.gender)
                    || l.role == Relation.PARENT && known.size() >= 2
                    || l.role == Relation.CHILD && p.children != null && p.children <= known.size()
                    || l.role == Relation.SIBLING && p.siblings != null && p.siblings <= known.size()) continue outer;
                if (l.role == Relation.SIBLING && (!Collections.disjoint(known,q.links.get(Relation.SIBLING))
                        || !Collections.disjoint(p.links.get(Relation.PARENT),q.links.get(Relation.PARENT)))) score++;
                if (l.role == Relation.SPOUSE && !Collections.disjoint(p.links.get(Relation.CHILD),q.links.get(Relation.CHILD))) score++;
            }
            if (score > max) { result = p; max = score; }
            else if (score == max) result = null;
        }
        return result;
    }

    private void opposite(Person a, Person b) {
        if (a.gender != null) b.gender = b.merge("gender",b.gender,a.gender == Gender.M ? Gender.F : Gender.M);
        else if (b.gender != null) opposite(b,a);
    }

    private final List<Map.Entry<Person, Link>> ambiguous = new ArrayList<>();

    private void apply(Person p, Fragment fragment) {
        Person d = fragment.data;
        p.gender = p.merge("gender",p.gender,d.gender);
        p.children = p.merge("children",p.children,d.children);
        p.siblings = p.merge("siblings",p.siblings,d.siblings);
        for (Link link : fragment.links) {
            List<Person> targets = candidates(link.target);
            if (targets.size()==1) connect(p,link,targets.get(0));
            else ambiguous.add(Map.entry(p,link));
        }
    }

    private void connect(Person p, Link link, Person target) {
        target.gender = target.merge("gender",target.gender,link.gender);
        p.connect(link.role,target);
    }

    private List<Person> candidates(String key) {
        if (ids.containsKey(key)) return List.of(ids.get(key));
        if (!names.containsKey(key)) throw new IllegalArgumentException("Не найден: " + key);
        return names.get(key);
    }
}
