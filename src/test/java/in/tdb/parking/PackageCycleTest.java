package in.tdb.parking;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Reads the imports of the main sources; no two top-level packages may depend on each other. */
class PackageCycleTest {

    private static final Path ROOT = Path.of("src/main/java/in/tdb/parking");
    private static final Pattern IMPORT =
            Pattern.compile(
                    "^import (?:static )?in\\.tdb\\.parking\\.(\\w+)\\.", Pattern.MULTILINE);

    @Test
    void packages_importsBetweenThem_formNoCycle() throws IOException {
        Map<String, Set<String>> uses = dependencies();

        List<String> cyclic =
                uses.keySet().stream()
                        .filter(start -> reaches(uses, start, start, new TreeSet<>()))
                        .sorted()
                        .toList();

        assertThat(uses).containsKeys("ground", "window", "booking");
        assertThat(cyclic).isEmpty();
    }

    private static Map<String, Set<String>> dependencies() throws IOException {
        Map<String, Set<String>> uses = new HashMap<>();
        try (Stream<Path> files = Files.walk(ROOT)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                Path relative = ROOT.relativize(file);
                if (relative.getNameCount() < 2) {
                    continue;
                }
                String from = relative.getName(0).toString();
                Set<String> targets = uses.computeIfAbsent(from, key -> new TreeSet<>());
                IMPORT.matcher(Files.readString(file))
                        .results()
                        .map(match -> match.group(1))
                        .filter(to -> !to.equals(from))
                        .forEach(targets::add);
            }
        }
        return uses;
    }

    private static boolean reaches(
            Map<String, Set<String>> uses, String from, String goal, Set<String> seen) {
        for (String next : new ArrayList<>(uses.getOrDefault(from, Set.of()))) {
            if (next.equals(goal) || (seen.add(next) && reaches(uses, next, goal, seen))) {
                return true;
            }
        }
        return false;
    }
}
