package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.AbstractValue;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.ComputerConfig;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.nbt.CompoundTag;

import com.google.common.hash.Hashing;

import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterOutputStream;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * The {@code data} component: encoding, compression and hashing (tier 1), encryption and secure random data
 * (tier 2), and elliptic curve keys for key agreement and signatures (tier 3). Operations cost energy depending on
 * how complex they are and how much data they process.
 */
public abstract class DataCard extends ManagedEnvironment implements DeviceInfo {

    private static final ThreadLocal<SecureRandom> RANDOM = ThreadLocal.withInitial(SecureRandom::new);

    protected DataCard() {
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Neighbors)
                .withComponent("data", Visibility.Neighbors)
                .withConnector()
                .create());
    }

    private static Map<String, String> deviceInfo(String product) {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Processor,
                DeviceAttribute.Description, "Data processor card",
                DeviceAttribute.Vendor, "S.C. Ltd.",
                DeviceAttribute.Product, product);
    }

    // ----------------------------------------------------------------------- //
    // Costs

    private static PowerConfig power() {
        return ConfigModules.get(PowerConfig.class);
    }

    /** Charges for processing the data in the first argument, which it returns. Large data pauses the caller. */
    protected byte[] checkCost(Context context, Arguments args, double baseCost, double byteCost) throws Exception {
        byte[] data = args.checkByteArray(0);
        ComputerConfig config = ConfigModules.get(ComputerConfig.class);
        if (data.length > config.dataCardHardLimit) {
            throw new IllegalArgumentException("data size limit exceeded");
        }
        checkCost(baseCost + data.length * byteCost);
        if (data.length > config.dataCardSoftLimit) {
            context.pause(config.dataCardTimeout);
        }
        return data;
    }

    protected void checkCost(double cost) throws Exception {
        if (node() instanceof Connector connector && !connector.tryChangeBuffer(-cost)) {
            throw new Exception("not enough energy");
        }
    }

    protected byte[] trivialCost(Context context, Arguments args) throws Exception {
        return checkCost(context, args, power().dataCardTrivial, power().dataCardTrivialByte);
    }

    protected byte[] simpleCost(Context context, Arguments args) throws Exception {
        return checkCost(context, args, power().dataCardSimple, power().dataCardSimpleByte);
    }

    protected byte[] complexCost(Context context, Arguments args) throws Exception {
        return checkCost(context, args, power().dataCardComplex, power().dataCardComplexByte);
    }

    protected byte[] asymmetricCost(Context context, Arguments args) throws Exception {
        return checkCost(context, args, power().dataCardAsymmetric, power().dataCardComplexByte);
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true,
              doc = "function():number -- The maximum size of data that can be passed to other functions of the card.")
    public Object[] getLimit(Context context, Arguments args) {
        return new Object[] { ConfigModules.get(ComputerConfig.class).dataCardHardLimit };
    }

    // ----------------------------------------------------------------------- //

    /** Encoding, compression and hashing. */
    public static class Tier1 extends DataCard {

        private static final Map<String, String> DEVICE_INFO = deviceInfo("SC01D H45h3r");

        @Override
        public Map<String, String> getDeviceInfo() {
            return DEVICE_INFO;
        }

        @Callback(direct = true,
                  limit = 32,
                  doc = "function(data:string):string -- Applies base64 encoding to the data.")
        public Object[] encode64(Context context, Arguments args) throws Exception {
            return new Object[] { Base64.getEncoder().encode(trivialCost(context, args)) };
        }

        @Callback(direct = true,
                  limit = 32,
                  doc = "function(data:string):string -- Applies base64 decoding to the data.")
        public Object[] decode64(Context context, Arguments args) throws Exception {
            return new Object[] { Base64.getMimeDecoder().decode(trivialCost(context, args)) };
        }

        @Callback(direct = true,
                  limit = 4,
                  doc = "function(data:string):string -- Applies deflate compression to the data.")
        public Object[] deflate(Context context, Arguments args) throws Exception {
            byte[] data = complexCost(context, args);
            ByteArrayOutputStream result = new ByteArrayOutputStream(512);
            try (DeflaterOutputStream output = new DeflaterOutputStream(result)) {
                output.write(data);
            }
            return new Object[] { result.toByteArray() };
        }

        @Callback(direct = true,
                  limit = 4,
                  doc = "function(data:string):string -- Applies inflate decompression to the data.")
        public Object[] inflate(Context context, Arguments args) throws Exception {
            byte[] data = complexCost(context, args);
            ByteArrayOutputStream result = new ByteArrayOutputStream(512);
            try (InflaterOutputStream output = new InflaterOutputStream(result)) {
                output.write(data);
            }
            return new Object[] { result.toByteArray() };
        }

        @Callback(direct = true,
                  limit = 32,
                  doc = "function(data:string):string -- Computes CRC-32 hash of the data. Result is binary data.")
        public Object[] crc32(Context context, Arguments args) throws Exception {
            return new Object[] { Hashing.crc32().hashBytes(trivialCost(context, args)).asBytes() };
        }

        @SuppressWarnings("deprecation") // MD5 is what programs ask for.
        @Callback(direct = true,
                  limit = 8,
                  doc = "function(data:string):string -- Computes MD5 hash of the data. Result is binary data.")
        public Object[] md5(Context context, Arguments args) throws Exception {
            return new Object[] { Hashing.md5().hashBytes(simpleCost(context, args)).asBytes() };
        }

        @Callback(direct = true,
                  limit = 4,
                  doc = "function(data:string):string -- Computes SHA2-256 hash of the data. Result is binary data.")
        public Object[] sha256(Context context, Arguments args) throws Exception {
            return new Object[] { Hashing.sha256().hashBytes(complexCost(context, args)).asBytes() };
        }
    }

    /** Adds HMACs, AES encryption and secure random data. */
    public static class Tier2 extends Tier1 {

        private static final Map<String, String> DEVICE_INFO = deviceInfo("SC02D Cryptic");

        @Override
        public Map<String, String> getDeviceInfo() {
            return DEVICE_INFO;
        }

        @Override
        @Callback(direct = true,
                  limit = 8,
                  doc = "function(data:string[, hmacKey:string]):string -- Computes MD5 hash of the data. Result is binary data.")
        public Object[] md5(Context context, Arguments args) throws Exception {
            if (args.count() > 1) {
                return new Object[] { hmac(simpleCost(context, args), args.checkByteArray(1), "HmacMD5") };
            }
            return super.md5(context, args);
        }

        @Override
        @Callback(direct = true,
                  limit = 4,
                  doc = "function(data:string[, hmacKey:string]):string -- Computes SHA2-256 hash of the data. Result is binary data.")
        public Object[] sha256(Context context, Arguments args) throws Exception {
            if (args.count() > 1) {
                return new Object[] { hmac(complexCost(context, args), args.checkByteArray(1), "HmacSHA256") };
            }
            return super.sha256(context, args);
        }

        @Callback(direct = true,
                  limit = 8,
                  doc = "function(data:string, key: string, iv:string):string -- Encrypt data with AES. Result is binary data.")
        public Object[] encrypt(Context context, Arguments args) throws Exception {
            return crypt(context, args, Cipher.ENCRYPT_MODE);
        }

        @Callback(direct = true,
                  limit = 8,
                  doc = "function(data:string, key:string, iv:string):string -- Decrypt data with AES.")
        public Object[] decrypt(Context context, Arguments args) throws Exception {
            return crypt(context, args, Cipher.DECRYPT_MODE);
        }

        @Callback(direct = true, limit = 4, doc = "function(len:number):string -- Generates secure random binary data.")
        public Object[] random(Context context, Arguments args) throws Exception {
            int length = args.checkInteger(0);
            if (length <= 0 || length > 1024) {
                throw new IllegalArgumentException("length must be in range [1..1024]");
            }
            PowerConfig power = ConfigModules.get(PowerConfig.class);
            checkCost(power.dataCardComplex + power.dataCardComplexByte * length);
            byte[] result = new byte[length];
            RANDOM.get().nextBytes(result);
            return new Object[] { result };
        }

        private Object[] crypt(Context context, Arguments args, int mode) throws Exception {
            byte[] data = simpleCost(context, args);
            byte[] key = args.checkByteArray(1);
            if (key.length != 16) {
                throw new IllegalArgumentException("expected a 128-bit AES key");
            }
            byte[] iv = args.checkByteArray(2);
            if (iv.length != 16) {
                throw new IllegalArgumentException("expected a 128-bit AES IV");
            }
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            return new Object[] { cipher.doFinal(data) };
        }

        private static byte[] hmac(byte[] data, byte[] key, String algorithm) throws GeneralSecurityException {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(key, algorithm));
            return mac.doFinal(data);
        }
    }

    /** Adds elliptic curve keys: key agreement (ECDH) and signatures (ECDSA). */
    public static class Tier3 extends Tier2 {

        private static final Map<String, String> DEVICE_INFO = deviceInfo("SC03D Signer");

        @Override
        public Map<String, String> getDeviceInfo() {
            return DEVICE_INFO;
        }

        @Callback(direct = true,
                  limit = 1,
                  doc = "function([bitLen:number]):userdata, userdata -- Generates key pair. Returns: public, private keys. Allowed key lengths: 256, 384 bits.")
        public Object[] generateKeyPair(Context context, Arguments args) throws Exception {
            checkCost(ConfigModules.get(PowerConfig.class).dataCardAsymmetric);
            int bits = args.optInteger(0, 384);
            if (bits != 256 && bits != 384) {
                throw new IllegalArgumentException("invalid key length, must be 256 or 384");
            }
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(bits, RANDOM.get());
            KeyPair pair = generator.generateKeyPair();
            return new Object[] { new ECUserdata(pair.getPublic()), new ECUserdata(pair.getPrivate()) };
        }

        @Callback(direct = true,
                  limit = 8,
                  doc = "function(data:string, type:string):userdata -- Restores key from its string representation.")
        public Object[] deserializeKey(Context context, Arguments args) throws Exception {
            byte[] data = simpleCost(context, args);
            return new Object[] { new ECUserdata(ECUserdata.deserializeKey(args.checkString(1), data)) };
        }

        @Callback(direct = true,
                  limit = 1,
                  doc = "function(priv:userdata, pub:userdata):string -- Generates a shared key. ecdh(a.priv, b.pub) == ecdh(b.priv, a.pub)")
        public Object[] ecdh(Context context, Arguments args) throws Exception {
            checkCost(ConfigModules.get(PowerConfig.class).dataCardAsymmetric);
            Key privateKey = checkKey(args, 0, false).value();
            Key publicKey = checkKey(args, 1, true).value();
            KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
            agreement.init(privateKey);
            agreement.doPhase(publicKey, true);
            return new Object[] { agreement.generateSecret() };
        }

        @Callback(direct = true,
                  limit = 1,
                  doc = "function(data:string, key:userdata[, sig:string]):string or boolean -- Signs or verifies data.")
        public Object[] ecdsa(Context context, Arguments args) throws Exception {
            byte[] data = asymmetricCost(context, args);
            ECUserdata key = checkKey(args, 1, null);
            byte[] signature = args.optByteArray(2, null);
            Signature signer = Signature.getInstance("SHA256withECDSA");
            if (signature != null) {
                if (!(key.value() instanceof PublicKey publicKey)) {
                    throw new IllegalArgumentException("public key expected");
                }
                signer.initVerify(publicKey);
                signer.update(data);
                return new Object[] { signer.verify(signature) };
            }
            if (!(key.value() instanceof PrivateKey privateKey)) {
                throw new IllegalArgumentException("private key expected");
            }
            signer.initSign(privateKey);
            signer.update(data);
            return new Object[] { signer.sign() };
        }

        /** The key in the argument; if the kind is given, it must be a public (true) or private (false) key. */
        private static ECUserdata checkKey(Arguments args, int index, Boolean isPublic) {
            Object value = args.checkAny(index);
            if (!(value instanceof ECUserdata key)) {
                throw new IllegalArgumentException("bad argument #" + (index + 1) + " (userdata expected, got " +
                        (value == null ? "no value" : value.getClass().getName()) + ")");
            }
            if (isPublic != null && key.isPublic() != isPublic) {
                throw new IllegalArgumentException(
                        (isPublic ? "public" : "private") + " key expected at " + (index + 1));
            }
            return key;
        }
    }

    // ----------------------------------------------------------------------- //

    /** An elliptic curve key, as userdata in computers. Saved with the computer, like the original's. */
    public static class ECUserdata extends AbstractValue {

        public static final String PRIVATE_TYPE = "ec-private";
        public static final String PUBLIC_TYPE = "ec-public";

        private Key value;

        /** For loading. */
        public ECUserdata() {}

        public ECUserdata(Key value) {
            this.value = value;
        }

        public Key value() {
            return value;
        }

        public boolean isPublic() {
            return value instanceof ECPublicKey;
        }

        public String keyType() {
            return isPublic() ? PUBLIC_TYPE : PRIVATE_TYPE;
        }

        @Callback(direct = true, doc = "function():boolean -- Returns whether key is public.")
        public Object[] isPublic(Context context, Arguments args) {
            return new Object[] { isPublic() };
        }

        @Callback(direct = true, doc = "function():string -- Returns type of key.")
        public Object[] keyType(Context context, Arguments args) {
            return new Object[] { keyType() };
        }

        @Callback(direct = true,
                  limit = 4,
                  doc = "function():string -- Returns string representation of key. Result is binary data.")
        public Object[] serialize(Context context, Arguments args) {
            return new Object[] { value.getEncoded() };
        }

        public static Key deserializeKey(String type, byte[] data) throws GeneralSecurityException {
            KeyFactory factory = KeyFactory.getInstance("EC");
            return switch (type) {
                case PRIVATE_TYPE -> factory.generatePrivate(new PKCS8EncodedKeySpec(data));
                case PUBLIC_TYPE -> factory.generatePublic(new X509EncodedKeySpec(data));
                default -> throw new IllegalArgumentException("invalid key type, must be ec-public or ec-private");
            };
        }

        @Override
        public void load(CompoundTag nbt) {
            try {
                value = deserializeKey(nbt.getString("Type"), nbt.getByteArray("Data"));
            } catch (GeneralSecurityException | IllegalArgumentException e) {
                value = null;
            }
        }

        @Override
        public void save(CompoundTag nbt) {
            if (value != null) {
                nbt.putString("Type", keyType());
                nbt.putByteArray("Data", value.getEncoded());
            }
        }
    }
}
