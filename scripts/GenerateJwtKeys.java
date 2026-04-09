import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

public class GenerateJwtKeys {
    private static String toPem(String type, byte[] der) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(der);
        return "-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----\n";
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("Usage: GenerateJwtKeys <privatePemPath> <publicPemPath>");
            System.exit(1);
        }

        Path privatePath = Path.of(args[0]);
        Path publicPath = Path.of(args[1]);

        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();

        String privatePem = toPem("PRIVATE KEY", kp.getPrivate().getEncoded());
        String publicPem = toPem("PUBLIC KEY", kp.getPublic().getEncoded());

        Files.writeString(privatePath, privatePem, StandardCharsets.US_ASCII);
        Files.writeString(publicPath, publicPem, StandardCharsets.US_ASCII);

        System.out.println("JWT keys generated:");
        System.out.println("private=" + privatePath);
        System.out.println("public=" + publicPath);
    }
}
