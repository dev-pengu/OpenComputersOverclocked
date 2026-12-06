package io.pengudev.opencomputers.common.apidoc;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentDocsTest {

    private static ComponentDoc doc(String group, String name, Consumer<ComponentDoc.Builder> definition) {
        ComponentDoc.Builder builder = new ComponentDoc.Builder(group, name);
        definition.accept(builder);
        return builder.build();
    }

    private static List<String> problems(ComponentDoc... docs) {
        return ComponentDocs.problems(List.of(docs), Set.of("blocks", "my_addon"), "io/screen"::equals,
                "gpu"::equals);
    }

    @Test
    void completeDocsHaveNoProblems() {
        assertEquals(List.of(), problems(doc("my_addon", "widget", doc -> doc.from(Object.class)
                .summary("Draws with a $(l:api:gpu)gpu$(/l) on a $(l:io/screen)screen$(/l).")
                .signal("widget_stopped", "address", "It $(o)stopped$().")
                .guide("io/screen"))));
    }

    @Test
    void everyProblemIsListed() {
        List<String> problems = problems(
                doc("nowhere", "Bad-Name", doc -> doc.summary("$(bogus)")),
                doc("blocks", "links", doc -> doc.from(Object.class)
                        .summary("See $(l:api:nothing)this$(/l) and $(l:io/missing)that$(/l).")
                        .guide("io/gone")),
                doc("blocks", "links", doc -> doc.from(Object.class).summary("Again.")));
        String all = String.join("\n", problems);
        for (String expected : new String[] { "group that doesn't exist", "lowercase letters", "no environment class",
                "Unknown markup $(bogus)", "links to api:nothing", "links to io/missing", "guide entry io/gone",
                "documented twice" }) {
            assertTrue(all.contains(expected), () -> "Missing \"" + expected + "\" in:\n" + all);
        }
        assertTrue(problems(doc("blocks", "empty", doc -> doc.from(Object.class))).get(0).contains("no summary"));
    }
}
