package better.jagexlauncher.client;

import better.jagexlauncher.launcher.LauncherPatcher;
import better.jagexlauncher.launcher.core.Datastore;
import better.jagexlauncher.launcher.core.LauncherSource;
import better.jagexlauncher.launcher.core.Registry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Adds clients to a copy of the launcher with the commands of the installer, starts one as the launcher would, and removes them.
 * Arguments: a channel or launcher, the plugin's jar, a folder to work in. The clients are in the user's registry meanwhile.
 */
public final class ClientCheck {

    private static final String FIRST = "Build check 1";
    private static final String SECOND = "Build check 2";

    private static Path dir;
    private static Path exe;
    private static String plugin;
    private static int failed;

    private ClientCheck() {}

    /** The client that is started: writes down what it got. */
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            Files.writeString(Path.of("started.txt"), new String(
                ClientCheck.class.getResourceAsStream("/name.txt").readAllBytes(), StandardCharsets.UTF_8) + " with session "
                + System.getenv("JX_SESSION_ID") + " in " + Path.of("").toAbsolutePath());
            return;
        }
        Path stock = LauncherSource.isChannel(args[0]) ? LauncherSource.get(args[0]) : Path.of(args[0]);
        plugin = Path.of(args[1]).toAbsolutePath().toString();
        dir = Path.of(args[2], "a folder").toAbsolutePath();
        delete(dir);
        exe = Files.createDirectories(dir.resolve("launcher")).resolve("JagexLauncher.exe");
        Files.copy(stock, exe, StandardCopyOption.REPLACE_EXISTING);
        try {
            questions();
            clients();
        } finally {
            run("uninstallAll");
        }
        check("all is removed", Arrays.equals(Files.readAllBytes(exe), Files.readAllBytes(stock)) && !inRegistry(FIRST)
            && !inRegistry(SECOND) && !Files.exists(folder("buildcheck1")) && !Files.exists(folder("buildcheck2")));
        System.out.println("clientCheck: " + (failed == 0 ? "all is well" : failed + " FAILED"));
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void questions() throws Exception {
        List<String> questions = run("questions", plugin);
        check("asks for a jar and a name: " + questions, questions.size() == 3 && questions.get(0).isEmpty()
            && questions.get(1).startsWith("client\tFILE\t1\t\tjar\t") && questions.get(2).startsWith("name\tTEXT\t1\t\t\t"));
        Path good = jar("good.jar", ClientCheck.class.getName(), null, 55);
        refused("no jar", FIRST, dir.resolve("nothing.jar"), "does not exist");
        refused("not a jar", FIRST, Files.writeString(dir.resolve("text.jar"), "text"), "cannot be read");
        refused("another file", FIRST, Files.writeString(dir.resolve("text.txt"), "text"), "ends in .jar");
        refused("no main class", FIRST, jar("nomain.jar", null, null, 55), "Main-Class");
        refused("needs other jars", FIRST, jar("path.jar", ClientCheck.class.getName(), "lib.jar", 55), "other files");
        refused("a newer Java", FIRST, jar("newer.jar", ClientCheck.class.getName(), null, 44 + 99), "needs Java 99");
        refused("no name", "", good, "Not filled in");
        refused("a wrong name", "a\"b", good, "letters, digits");
        refused("a name of the launcher", "Main", good, "already uses");
        check("nothing was changed", !Files.exists(exe.resolveSibling("components/state.json")));
    }

    private static void refused(String what, String name, Path jar, String reason) throws Exception {
        String problem = run("check", plugin, answers(name, jar)).get(0);
        check("refuses " + what + ": " + problem, problem.contains(reason));
    }

    private static void clients() throws Exception {
        Path jar = jar("good.jar", ClientCheck.class.getName(), null, 55);
        check("adds a client", run("install", plugin, answers(FIRST, jar)).equals(List.of("")) && has("buildcheck1")
            && inRegistry(FIRST));
        Files.delete(jar);
        start("buildcheck1", "good.jar");
        check("replaces the jar of a client", run("install", plugin, answers(FIRST, jar("new.jar", ClientCheck.class.getName(), null,
            55))).equals(List.of("")) && has("buildcheck1") && inRegistry(FIRST));
        start("buildcheck1", "new.jar");
        jar = jar("good.jar", ClientCheck.class.getName(), null, 55);
        check("adds a second one", run("install", plugin, answers(SECOND, jar)).equals(List.of("")) && has("buildcheck1")
            && has("buildcheck2"));
        check("replaces a client with the same name", run("install", plugin, answers("Build-Check 1", jar)).equals(List.of(""))
            && has("buildcheck1") && has("buildcheck2") && inRegistry("Build-Check 1") && !inRegistry(FIRST));
        start("buildcheck1", "good.jar");
        check("removes one", run("uninstall", "custom-client-buildcheck1").equals(List.of("")) && !has("buildcheck1")
            && has("buildcheck2") && !inRegistry("Build-Check 1") && !Files.exists(folder("buildcheck1")));
        start("buildcheck2", "good.jar");
    }

    /** Does what the launcher does with the steps of the client. */
    private static void start(String client, String jar) throws Exception {
        String yaml = new String(files().get(client + ".yaml"), StandardCharsets.UTF_8);
        String work = value(yaml, "  value");
        check(client + ": the launcher finds it", Files.isRegularFile(Path.of(value(yaml, "  path"))));
        ProcessBuilder launch = new ProcessBuilder(value(yaml, "    gameExe-win"), value(yaml, "  arguments"));
        launch.environment().put("JX_SESSION_ID", "test");
        Path result = Path.of(work, "started.txt");
        Files.deleteIfExists(result);
        int code = launch.directory(Path.of(work).toFile()).start().waitFor();
        check(client + " starts, with the login", code == 0 && Files.isRegularFile(result)
            && Files.readString(result).equals(jar + " with session test in " + work));
        check(client + ": the launcher does not wait to uninstall it", !yaml.contains("launcherManaged"));
    }

    /** The first value of {@code key}. */
    private static String value(String yaml, String key) {
        Matcher m = Pattern.compile("(?m)^" + key + ": \"(.*)\"$").matcher(yaml);
        return m.find() ? m.group(1).replace("\\\\", "\\") : "";
    }

    private static Path answers(String name, Path jar) throws IOException {
        return Files.writeString(dir.resolve("answers.txt"), "client\t" + jar + "\r\nname\t" + name + "\r\n");
    }

    /** A jar with this class, for another version of Java when {@code version} says so. */
    private static Path jar(String name, String main, String classPath, int version) throws IOException {
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        if (main != null) {
            manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, main);
        }
        if (classPath != null) {
            manifest.getMainAttributes().put(Attributes.Name.CLASS_PATH, classPath);
        }
        String file = ClientCheck.class.getName().replace('.', '/') + ".class";
        byte[] code = ClientCheck.class.getClassLoader().getResourceAsStream(file).readAllBytes();
        code[7] = (byte) version;
        Path jar = dir.resolve(name);
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
            out.putNextEntry(new JarEntry(file));
            out.write(code);
            out.putNextEntry(new JarEntry("name.txt"));
            out.write(name.getBytes(StandardCharsets.UTF_8));
        }
        return jar;
    }

    private static List<String> run(String command, Object... more) throws Exception {
        Path result = dir.resolve("result.txt");
        Files.deleteIfExists(result);
        Path engine = Path.of(LauncherPatcher.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<String> all = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-Dbetterjagexlauncher.exe=" + exe, "-Dbetterjagexlauncher.installDir=" + exe.getParent(),
            "-Dbetterjagexlauncher.clientDir=" + dir.resolve("engine"), "-cp", engine.toString(),
            LauncherPatcher.class.getName(), "component", command));
        Stream.of(more).forEach(o -> all.add(o.toString()));
        all.add(result.toString());
        int code = new ProcessBuilder(all).redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.appendTo(dir.resolve("output.txt").toFile())).start().waitFor();
        return Files.exists(result) ? Files.readAllLines(result).stream().map(l -> l.replace("\uFEFF", ""))
            .collect(Collectors.toList()) : List.of("no answer, code " + code);
    }

    private static Map<String, byte[]> files() throws Exception {
        return Datastore.readZip(Datastore.decryptZip(Datastore.splitBlob(Files.readAllBytes(exe))));
    }

    private static boolean has(String client) throws Exception {
        Map<String, byte[]> files = files();
        String page = new String(files.get(Datastore.findBundle(files)), StandardCharsets.UTF_8);
        return files.containsKey(client + ".yaml") && page.contains("\"" + client + "\"")
            // With this, the launcher gives the client the login.
            && Pattern.compile("." + client + "\\]:\\{id:[^;]{0,150}gameSessionAuth:!0", Pattern.CASE_INSENSITIVE).matcher(page).find();
    }

    private static Path folder(String client) {
        return dir.resolve("plugins").resolve("custom-client-" + client);
    }

    private static boolean inRegistry(String name) {
        return Registry.read("HKCU", "SOFTWARE\\Jagex\\JagexLauncher\\" + name, "InstallLocation") != null;
    }

    private static void check(String what, boolean ok) {
        System.out.println((ok ? "  [ ok ] " : "  [FAIL] ") + what);
        failed += ok ? 0 : 1;
    }

    private static void delete(Path folder) throws IOException {
        if (Files.exists(folder)) {
            try (Stream<Path> files = Files.walk(folder)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                    Files.delete(file);
                }
            }
        }
    }
}
