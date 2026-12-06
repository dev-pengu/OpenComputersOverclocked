package io.pengudev.opencomputers.common.apidoc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MethodDocTest {

    private static MethodDoc parse(String doc) {
        return MethodDoc.parse("m", doc, false, Integer.MAX_VALUE).orElseThrow();
    }

    @Test
    void nestedOptionalsAndDefaults() {
        MethodDoc doc = parse("function(side:number[, face:number=side[, sneaky:boolean]]):boolean, string -- " +
                "Place a block.");
        assertEquals("boolean, string", doc.returns());
        assertEquals("Place a block.", doc.description());
        assertEquals(3, doc.params().size());
        assertFalse(doc.params().get(0).optional());
        assertTrue(doc.params().get(1).optional());
        assertEquals("side", doc.params().get(1).fallback());
        assertTrue(doc.params().get(2).optional());
        assertEquals("m(side:number[, face:number=side[, sneaky:boolean]]):boolean, string", doc.signature());
    }

    @Test
    void varargsAndNoResults() {
        MethodDoc doc = parse("function(address:string, port:number, data...) -- Send.");
        assertTrue(doc.params().get(2).varargs());
        assertEquals("data", doc.params().get(2).name());
        assertTrue(doc.returns().isEmpty());
    }

    @Test
    void leadingOptionalAndAlternativeTypes() {
        MethodDoc doc = parse("function([side:number, ]value:number or table):number -- Set.");
        assertTrue(doc.params().get(0).optional());
        assertFalse(doc.params().get(1).optional());
        assertEquals("number or table", doc.params().get(1).type());
    }

    @Test
    void untypedAndEmpty() {
        assertEquals("meta", parse("function(block:string[, meta]) -- Set.").params().get(1).name());
        assertTrue(parse("function():number -- Get.").params().isEmpty());
        assertTrue(parse("function(): string, number or boolean -- Get.").returns()
                .equals("string, number or boolean"));
    }

    @Test
    void freeTextIsNotASignature() {
        assertTrue(MethodDoc.parse("m", "Does a thing.", false, 1).isEmpty());
        assertTrue(MethodDoc.parse("m", "function() --", false, 1).isEmpty());
    }
}
