package io.pengudev.opencomputers.gametest;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.manual.ComponentGroups;
import io.pengudev.opencomputers.common.apidoc.ComponentDoc;
import io.pengudev.opencomputers.common.apidoc.ComponentDocs;
import io.pengudev.opencomputers.common.apidoc.MethodDoc;
import io.pengudev.opencomputers.common.manual.ManualBook;
import io.pengudev.opencomputers.common.manual.ManualMarkup;
import io.pengudev.opencomputers.common.registry.OCManuals;
import io.pengudev.opencomputers.server.machine.Callbacks;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import org.objectweb.asm.Type;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * The component API reference covers every component: each class with callbacks is documented, every doc has a
 * summary, valid markup and links, and every method's doc string is {@code function(args):returns -- description}.
 */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ComponentDocGameTests {

    /**
     * Groups whose components are fully written up (step 3 goes group by group): each needs an example, besides its
     * summary.
     */
    private static final Set<String> COMPLETE = Set.of(ComponentGroups.COMPUTERS, ComponentGroups.IO,
            ComponentGroups.CARDS, ComponentGroups.UPGRADES, ComponentGroups.BLOCKS,
            ComponentGroups.VANILLA, "appeng", "extendedae", "bloodmagic", "cofh", "enderstorage", "forestry",
            "gregtech", "railcraft", "tis3d", "create");

    private ComponentDocGameTests() {}

    /** Every class of the mod with callbacks (of a loaded mod's integration) is, or is a base of, a documented one. */
    @GameTest(template = "empty")
    public static void everyComponentIsDocumented(GameTestHelper helper) {
        List<Class<?>> documented = new ArrayList<>();
        for (ComponentDoc doc : ComponentDocs.all()) {
            doc.variants().forEach(variant -> documented.add(variant.environment()));
            doc.values().forEach(value -> documented.add(value.type()));
        }
        Type callback = Type.getType(Callback.class);
        Set<String> classes = new TreeSet<>();
        ModList.get().getModFileById(Constants.MOD_ID).getFile().getScanResult().getAnnotations().stream()
                .filter(annotation -> annotation.annotationType().equals(callback))
                .map(annotation -> annotation.clazz().getClassName())
                // Not the unit tests' environments.
                .filter(name -> name.startsWith("io.pengudev.opencomputers.") &&
                        !name.startsWith("io.pengudev.opencomputers.gametest.") &&
                        !name.matches(".*Test(\\$.*)?"))
                .forEach(classes::add);
        List<String> missing = new ArrayList<>();
        for (String name : classes) {
            Class<?> type;
            try {
                type = Class.forName(name, false, ComponentDocGameTests.class.getClassLoader());
            } catch (Throwable e) {
                continue; // An integration whose mod isn't loaded.
            }
            if (documented.stream().noneMatch(type::isAssignableFrom)) {
                missing.add(name);
            }
        }
        helper.assertTrue(!classes.isEmpty(), "No classes with callbacks found");
        helper.assertTrue(missing.isEmpty(), "Components without docs: " + missing);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void docsAreComplete(GameTestHelper helper) {
        ManualBook book = OCManuals.MANUAL.get();
        List<String> problems = new ArrayList<>();
        for (ComponentDoc doc : ComponentDocs.all()) {
            String where = doc.name() + " (" + doc.group() + ")";
            if (doc.summary().isBlank()) {
                problems.add(where + " has no summary");
            }
            if (COMPLETE.contains(doc.group()) && doc.example() == null) {
                problems.add(where + " has no example");
            }
            List<String> texts = new ArrayList<>(List.of(doc.summary()));
            if (doc.obtain() != null) {
                texts.add(doc.obtain());
            }
            doc.signals().forEach(signal -> texts.add(signal.description()));
            doc.values().forEach(value -> texts.add(value.summary()));
            for (String text : texts) {
                ManualMarkup.parse(text, ManualMarkup.Palette.PLAIN).problems()
                        .forEach(problem -> problems.add(where + ": " + problem));
                for (String link : ManualMarkup.linkedEntries(text)) {
                    boolean found = link.startsWith("api:") ? ComponentDocs.byId(link.substring(4)).isPresent() :
                            book.entry(link.contains("#") ? link.substring(0, link.indexOf('#')) : link)
                                    .isPresent();
                    if (!found) {
                        problems.add(where + " links to " + link + ", which doesn't exist");
                    }
                }
            }
            doc.guide().stream().filter(entry -> book.entry(entry).isEmpty())
                    .forEach(entry -> problems.add(where + " leads to guide entry " + entry + ", which doesn't exist"));
            for (ComponentDoc.Variant variant : doc.variants()) {
                if (Callbacks.fromClass(variant.environment()).isEmpty() && doc.signals().isEmpty()) {
                    problems.add(where + ": " + variant.environment().getName() + " has no methods or signals");
                }
                if (Modifier.isAbstract(variant.environment().getModifiers())) {
                    problems.add(where + ": " + variant.environment().getName() + " is abstract");
                }
            }
            Stream.concat(Stream.of(variantsOf(doc)), doc.values().stream().map(ComponentDoc.Value::type))
                    .flatMap(type -> Callbacks.fromClass(type).entrySet().stream())
                    .forEach(callback -> {
                        Callback annotation = callback.getValue().annotation();
                        if (MethodDoc.parse(callback.getKey(), annotation.doc(), annotation.direct(),
                                annotation.limit()).isEmpty()) {
                            problems.add(where + ": " + callback.getKey() + "'s doc isn't function(args):returns " +
                                    "-- description: " + annotation.doc());
                        }
                    });
        }
        helper.assertTrue(problems.isEmpty(), "Component doc problems:\n  " + String.join("\n  ", problems));
        helper.succeed();
    }

    private static Class<?>[] variantsOf(ComponentDoc doc) {
        return doc.variants().stream().map(ComponentDoc.Variant::environment).toArray(Class<?>[]::new);
    }

    /** Addons add docs during loading; once the game has loaded, the reference is complete. */
    @GameTest(template = "empty")
    public static void referenceIsFrozenAfterLoading(GameTestHelper helper) {
        var manual = io.pengudev.opencomputers.api.OpenComputersAPI.get().manual();
        boolean threw = false;
        try {
            manual.addComponentDoc(io.pengudev.opencomputers.api.manual.ComponentGroups.BLOCKS, "late",
                    doc -> doc.summary("Too late."));
        } catch (IllegalStateException e) {
            threw = true;
        }
        helper.assertTrue(threw, "Adding a doc after loading should throw");
        helper.assertTrue(ComponentDocs.get("late").isEmpty(), "The late doc shouldn't be added");
        helper.assertTrue(ComponentDocs.groups().get(0).id().equals("computers"), "Open Computers' groups first");
        helper.succeed();
    }
}
