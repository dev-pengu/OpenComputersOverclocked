package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.testutil.ServerSideExtension;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ServerSideExtension.class)
class DataCardTest {

    private FileSystemComponentTest.Computer computer;

    @BeforeEach
    void setUp() {
        ServerSideExtension.config(PowerConfig.class).ignorePower = true;
        computer = new FileSystemComponentTest.Computer();
        NetworkAPIImpl.INSTANCE.joinNewNetwork(computer.node);
    }

    private Component install(DataCard card) {
        computer.node.connect(card.node());
        return (Component) card.node();
    }

    private Object[] call(Component card, String method, Object... args) throws Exception {
        return card.invoke(method, computer, args);
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static String hex(Object value) {
        return HexFormat.of().formatHex((byte[]) value);
    }

    @Test
    void tierOneEncodesAndHashes() throws Exception {
        Component card = install(new DataCard.Tier1());

        assertEquals("data", card.name());
        assertArrayEquals(bytes("aGVsbG8="), (byte[]) call(card, "encode64", (Object) bytes("hello"))[0]);
        assertArrayEquals(bytes("hello"), (byte[]) call(card, "decode64", (Object) bytes("aGVsbG8="))[0]);
        assertEquals("86a61036", hex(call(card, "crc32", (Object) bytes("hello"))[0]));
        assertEquals("5d41402abc4b2a76b9719d911017c592", hex(call(card, "md5", (Object) bytes("hello"))[0]));
        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
                hex(call(card, "sha256", (Object) bytes("hello"))[0]));
    }

    @Test
    void deflateAndInflateRoundTrip() throws Exception {
        Component card = install(new DataCard.Tier1());
        byte[] data = bytes("hello ".repeat(100));

        byte[] compressed = (byte[]) call(card, "deflate", (Object) data)[0];

        assertTrue(compressed.length < data.length);
        assertArrayEquals(data, (byte[]) call(card, "inflate", (Object) compressed)[0]);
        assertThrows(Exception.class, () -> call(card, "inflate", (Object) bytes("not compressed")));
    }

    @Test
    void tierOneHasNoKeyedHashes() throws Exception {
        Component card = install(new DataCard.Tier1());

        // The key is ignored: a plain hash.
        assertEquals("5d41402abc4b2a76b9719d911017c592",
                hex(call(card, "md5", bytes("hello"), bytes("key"))[0]));
        assertThrows(Exception.class, () -> call(card, "encrypt", bytes("x"), new byte[16], new byte[16]));
    }

    @Test
    void tierTwoComputesHmacs() throws Exception {
        Component card = install(new DataCard.Tier2());
        byte[] message = bytes("The quick brown fox jumps over the lazy dog");

        // The examples from Wikipedia's HMAC article.
        assertEquals("80070713463e7749b90c2dc24911e275", hex(call(card, "md5", message, bytes("key"))[0]));
        assertEquals("f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
                hex(call(card, "sha256", message, bytes("key"))[0]));
        assertEquals("5d41402abc4b2a76b9719d911017c592", hex(call(card, "md5", (Object) bytes("hello"))[0]));
    }

    @Test
    void tierTwoEncryptsWithAes() throws Exception {
        Component card = install(new DataCard.Tier2());
        byte[] key = (byte[]) call(card, "random", 16)[0];
        byte[] iv = (byte[]) call(card, "random", 16)[0];

        byte[] encrypted = (byte[]) call(card, "encrypt", bytes("secret"), key, iv)[0];

        assertArrayEquals(bytes("secret"), (byte[]) call(card, "decrypt", encrypted, key, iv)[0]);
        assertThrows(IllegalArgumentException.class, () -> call(card, "encrypt", bytes("x"), new byte[8], iv));
        assertThrows(IllegalArgumentException.class, () -> call(card, "random", 0));
        assertThrows(IllegalArgumentException.class, () -> call(card, "random", 1025));
    }

    @Test
    void tierThreeAgreesOnSharedKeys() throws Exception {
        Component card = install(new DataCard.Tier3());
        Object[] alice = call(card, "generateKeyPair");
        Object[] bob = call(card, "generateKeyPair", 256);

        DataCard.ECUserdata alicePublic = (DataCard.ECUserdata) alice[0];
        assertTrue(alicePublic.isPublic());
        assertFalse(((DataCard.ECUserdata) alice[1]).isPublic());
        assertThrows(IllegalArgumentException.class, () -> call(card, "generateKeyPair", 512));

        // Keys of the same curve agree.
        Object[] bob384 = call(card, "generateKeyPair");
        assertArrayEquals((byte[]) call(card, "ecdh", alice[1], bob384[0])[0],
                (byte[]) call(card, "ecdh", bob384[1], alice[0])[0]);
        assertThrows(IllegalArgumentException.class, () -> call(card, "ecdh", alice[0], bob[0]),
                "the first key must be private");
    }

    @Test
    void tierThreeSignsAndVerifies() throws Exception {
        Component card = install(new DataCard.Tier3());
        Object[] pair = call(card, "generateKeyPair");

        byte[] signature = (byte[]) call(card, "ecdsa", bytes("message"), pair[1])[0];

        assertEquals(true, call(card, "ecdsa", bytes("message"), pair[0], signature)[0]);
        assertEquals(false, call(card, "ecdsa", bytes("other"), pair[0], signature)[0]);
        assertThrows(IllegalArgumentException.class, () -> call(card, "ecdsa", bytes("message"), pair[0]),
                "signing needs the private key");
    }

    @Test
    void keysSurviveSerialization() throws Exception {
        Component card = install(new DataCard.Tier3());
        DataCard.ECUserdata key = (DataCard.ECUserdata) call(card, "generateKeyPair")[0];

        byte[] serialized = (byte[]) key.serialize(computer, null)[0];
        DataCard.ECUserdata restored = (DataCard.ECUserdata) call(card, "deserializeKey", serialized, "ec-public")[0];

        assertEquals(key.value(), restored.value());
        var nbt = new net.minecraft.nbt.CompoundTag();
        key.save(nbt);
        DataCard.ECUserdata loaded = new DataCard.ECUserdata();
        loaded.load(nbt);
        assertEquals(key.value(), loaded.value());
    }

    @Test
    void dataIsLimitedAndLargeDataPauses() throws Exception {
        Component card = install(new DataCard.Tier1());
        ServerSideExtension.config(ComputerConfig.class).dataCardSoftLimit = 4;
        ServerSideExtension.config(ComputerConfig.class).dataCardHardLimit = 8;

        call(card, "crc32", (Object) bytes("12345"));

        assertEquals(1.0, computer.paused, 1e-9);
        assertEquals(8, call(card, "getLimit")[0]);
        assertThrows(IllegalArgumentException.class, () -> call(card, "crc32", (Object) bytes("123456789")));
    }

    @Test
    void operationsNeedEnergy() {
        Component card = install(new DataCard.Tier1());
        ServerSideExtension.config(PowerConfig.class).ignorePower = false;

        Exception e = assertThrows(Exception.class, () -> call(card, "md5", (Object) bytes("hello")));
        assertEquals("not enough energy", e.getMessage());
    }
}
