package pitwall;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads the saved Jolpica snapshots in examples/ for the test suite. */
final class TestUtil {

    private TestUtil() {
    }

    static String snapshot(String name) {
        try {
            return Files.readString(Path.of("examples", name));
        } catch (IOException e) {
            throw new AssertionError("missing test snapshot examples/" + name, e);
        }
    }
}
