package parser.analysis;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.*;

public class ExampleFilesTest {
    @Test
    public void shippedExamplesHaveTheirDeclaredOutcomes() throws Exception {
        Path examples = Path.of(System.getProperty("basedir", "."), "examples");
        for (String folder : new String[]{"valid", "invalid"}) {
            try (var files = Files.list(examples.resolve(folder))) {
                var inputs = files.filter(p -> p.toString().endsWith(".cpp")).toList();
                assertFalse(inputs.isEmpty());
                for (Path input : inputs) {
                    String source = Files.readString(input, StandardCharsets.UTF_8);
                    assertEquals(input.toString(), folder.equals("valid"), new Analyzer().analyze(source).isSuccess());
                }
            }
        }
    }
}
