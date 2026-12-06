import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;

/** Creates and uses the dedicated long-term JianYi release identity. */
public final class FreshSignAndVerify {
    private static final String ALIAS = "jianyi-release-2026";

    private static Path path(String value) { return Path.of(value).toAbsolutePath().normalize(); }
    private static void restrict(Path path, String permissions) throws IOException {
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString(permissions));
    }
    private static void regularPrivateFile(Path path) throws IOException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Expected a regular local file: " + path);
        restrict(path, "rw-------");
    }
    private static char[] password(Path path) throws IOException {
        regularPrivateFile(path);
        String value = Files.readString(path).stripTrailing();
        if (value.length() < 16) throw new IOException("Password file is too short");
        return value.toCharArray();
    }
    private static void initialize(Path keystore, Path passFile) throws Exception {
        if (Files.exists(keystore, LinkOption.NOFOLLOW_LINKS) || Files.exists(passFile, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Initialization refuses existing identity files");
        Files.createDirectories(keystore.getParent());
        Files.createDirectories(passFile.getParent());
        byte[] secret = new byte[48];
        new SecureRandom().nextBytes(secret);
        try {
            Files.writeString(passFile, Base64.getEncoder().encodeToString(secret) + "\n", StandardOpenOption.CREATE_NEW);
            restrict(passFile, "rw-------");
            Path keytool = Path.of(System.getProperty("java.home"), "bin", "keytool");
            Process process = new ProcessBuilder(keytool.toString(), "-genkeypair", "-alias", ALIAS,
                    "-keystore", keystore.toString(), "-storetype", "PKCS12",
                    "-storepass:file", passFile.toString(), "-keypass:file", passFile.toString(),
                    "-keyalg", "RSA", "-keysize", "4096", "-sigalg", "SHA256withRSA",
                    "-validity", "10950", "-dname", "CN=JianYi, O=JianYi", "-noprompt")
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            if (process.waitFor() != 0) throw new IOException("Release identity generation failed");
            restrict(keystore, "rw-------");
            System.out.println("Dedicated JianYi release identity created.");
        } finally {
            Arrays.fill(secret, (byte) 0);
        }
    }
    private static ApkVerifier.Result verify(Path apk) throws Exception {
        return new ApkVerifier.Builder(apk.toFile()).setMinCheckedPlatformVersion(24).build().verify();
    }
    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    private static String fileSha256(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[65536];
            for (int count; (count = input.read(buffer)) != -1;) digest.update(buffer, 0, count);
        }
        return HexFormat.of().formatHex(digest.digest());
    }
    private static void sign(Path input, Path output, Path keystore, Path passFile) throws Exception {
        if (input.equals(output) || Files.exists(output, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Signing refuses overwrite or input/output collision");
        regularPrivateFile(keystore);
        char[] pass = password(passFile);
        try {
            KeyStore store = KeyStore.getInstance("PKCS12");
            try (InputStream stream = Files.newInputStream(keystore)) { store.load(stream, pass); }
            PrivateKey key = (PrivateKey) store.getKey(ALIAS, pass);
            java.security.cert.Certificate[] chain = store.getCertificateChain(ALIAS);
            if (key == null || chain == null) throw new IOException("Release identity is incomplete");
            List<X509Certificate> certificates = new ArrayList<>();
            for (java.security.cert.Certificate item : chain) certificates.add((X509Certificate) item);
            ApkSigner.SignerConfig config = new ApkSigner.SignerConfig.Builder("JIANYI", key, certificates).build();
            Files.createDirectories(output.getParent());
            new ApkSigner.Builder(List.of(config)).setInputApk(input.toFile()).setOutputApk(output.toFile())
                    .setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(true)
                    .setV4SigningEnabled(false).setOtherSignersSignaturesPreserved(false)
                    .setAlignmentPreserved(true).setCreatedBy("JianYi Android Release")
                    .build().sign();
            ApkVerifier.Result result = verify(output);
            writeReport(output, result, output.resolveSibling(output.getFileName() + ".verification.json"));
            if (!result.isVerified() || result.isVerifiedUsingV1Scheme()
                    || !result.isVerifiedUsingV2Scheme() || !result.isVerifiedUsingV3Scheme())
                throw new SecurityException("APK signature verification failed");
        } finally {
            Arrays.fill(pass, '\0');
        }
    }
    private static String json(Object value) {
        if (value == null) return "null";
        if (value instanceof String) return "\"" + value.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        if (value instanceof Boolean || value instanceof Number) return value.toString();
        if (value instanceof Map<?, ?>) {
            List<String> parts = new ArrayList<>();
            ((Map<?, ?>) value).forEach((key, item) -> parts.add(json(key.toString()) + ":" + json(item)));
            return "{" + String.join(",", parts) + "}";
        }
        if (value instanceof Collection<?>) {
            List<String> parts = new ArrayList<>();
            ((Collection<?>) value).forEach(item -> parts.add(json(item)));
            return "[" + String.join(",", parts) + "]";
        }
        return json(value.toString());
    }
    private static void writeReport(Path apk, ApkVerifier.Result result, Path report) throws Exception {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("apk", apk.toString());
        data.put("sha256", fileSha256(apk));
        data.put("verified", result.isVerified());
        data.put("v1", result.isVerifiedUsingV1Scheme());
        data.put("v2", result.isVerifiedUsingV2Scheme());
        data.put("v3", result.isVerifiedUsingV3Scheme());
        List<String> certificates = new ArrayList<>();
        for (X509Certificate certificate : result.getSignerCertificates()) certificates.add(sha256(certificate.getEncoded()));
        data.put("signer_certificate_sha256", certificates);
        List<String> errors = new ArrayList<>();
        for (ApkVerifier.IssueWithParams issue : result.getAllErrors()) errors.add(issue.toString());
        data.put("errors", errors);
        List<String> warnings = new ArrayList<>();
        for (ApkVerifier.IssueWithParams issue : result.getWarnings()) warnings.add(issue.toString());
        data.put("warnings", warnings);
        if (report != null) Files.writeString(report, json(data) + "\n", StandardOpenOption.CREATE_NEW);
        System.out.println(json(data));
    }
    public static void main(String[] args) throws Exception {
        String command = args.length == 0 ? "" : args[0];
        if ("init".equals(command) && args.length == 3) initialize(path(args[1]), path(args[2]));
        else if ("sign".equals(command) && args.length == 5)
            sign(path(args[1]), path(args[2]), path(args[3]), path(args[4]));
        else if ("verify".equals(command) && args.length == 2) writeReport(path(args[1]), verify(path(args[1])), null);
        else throw new IllegalArgumentException("Use init <keystore> <password-file> or sign <input> <output> <keystore> <password-file>");
    }
}
