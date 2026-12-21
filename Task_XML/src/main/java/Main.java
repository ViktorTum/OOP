import jakarta.xml.bind.*;
import javax.xml.XMLConstants;
import javax.xml.transform.*;
import javax.xml.transform.stream.*;
import javax.xml.validation.SchemaFactory;
import java.nio.file.*;

public class Main {
    public static void main(String[] args) throws Exception {
        Path input = Path.of(args.length > 0 ? args[0] : "input.xml");
        Path dir = Path.of(args.length > 1 ? args[1] : "out");
        Path xml = dir.resolve("people.xml");
        Path html = dir.resolve("family.html");
        if (input.toRealPath().equals(xml.toAbsolutePath().normalize()) ||
            input.toRealPath().equals(html.toAbsolutePath().normalize()))
            throw new IllegalArgumentException("Путь вывода совпадает с исходным файлом");
        Family family;
        try (var stream = Files.newInputStream(input)) {
            family = new ReaderXml().read(stream);
        }
        Files.createDirectories(dir);
        var schema = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
                .newSchema(Main.class.getResource("/people.xsd"));
        Marshaller writer = JAXBContext.newInstance(Family.class).createMarshaller();
        writer.setSchema(schema);
        writer.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT,true);
        writer.marshal(family,xml.toFile());
        schema.newValidator().validate(new StreamSource(xml.toFile()));
        var transform = TransformerFactory.newInstance()
                .newTransformer(new StreamSource(Main.class.getResource("/family.xsl").toExternalForm()));
        transform.transform(new StreamSource(xml.toFile()),new StreamResult(html.toFile()));
        System.out.println("Людей: " + family.people.size() + ". Файлы: " + xml + ", " + html);
    }
}
