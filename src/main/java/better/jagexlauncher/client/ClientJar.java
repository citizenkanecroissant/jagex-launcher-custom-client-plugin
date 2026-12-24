package better.jagexlauncher.client;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** Looks whether a jar can be started as a client. */
final class ClientJar {

    /** The version of a class file is that of Java plus this: 55 for Java 11. */
    private static final int CLASS_VERSION_OF_JAVA_0 = 44;

    private ClientJar() {}

    /** What is wrong with {@code jar}, or null. */
    static String problemWith(Path jar) {
        try (JarFile file = new JarFile(jar.toFile())) {
            Attributes manifest = file.getManifest() == null ? new Attributes() : file.getManifest().getMainAttributes();
            String main = manifest.getValue(Attributes.Name.MAIN_CLASS);
            JarEntry entry = main == null ? null : file.getJarEntry(main.trim().replace('.', '/') + ".class");
            if (entry == null) {
                return "This jar cannot be started: it does not say which class is its program (Main-Class).";
            }
            if (manifest.getValue(Attributes.Name.CLASS_PATH) != null) {
                return "This jar needs other files next to it. Choose one that has everything in it.";
            }
            try (DataInputStream in = new DataInputStream(file.getInputStream(entry))) {
                in.readInt();
                in.readUnsignedShort();
                int java = in.readUnsignedShort() - CLASS_VERSION_OF_JAVA_0;
                int ours = Runtime.version().feature();
                return java <= ours ? null : "This client needs Java " + java + ", and the launcher starts it with Java " + ours + ".";
            }
        } catch (IOException e) {
            return "This jar cannot be read: " + e.getMessage();
        }
    }
}
