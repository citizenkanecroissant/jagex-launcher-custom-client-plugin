package better.jagexlauncher.client;

import better.jagexlauncher.launcher.core.ComponentProvider;
import better.jagexlauncher.launcher.core.RegistryEntry;
import better.jagexlauncher.launcher.core.RulesRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** One client in the launcher: its jar, started with the Java of the installer. */
final class Client implements ComponentProvider {

    /** The options for Java, in a file next to the jar. So no path has to be quoted for the launcher. */
    static final String ARGUMENTS = "client.args";
    /** The launcher reads a key per client here. */
    private static final String REGISTRY = "SOFTWARE\\Jagex\\JagexLauncher\\";
    /** Names of the launcher's own steps. */
    private static final List<String> TAKEN = List.of("main", "app", "selfupdate", "dragonwilds", "olympia");

    private final String name;
    private final String jar;
    private final Path folder;
    private final Path java;

    /** @param jar the engine's copy of the jar, in {@code folder} */
    Client(String name, String jar, Path folder, Path java) {
        this.name = name;
        this.jar = jar;
        this.folder = folder;
        this.java = java;
    }

    /** What is wrong with the name, or null. It is used in the registry and in the launcher's own files. */
    static String problemWithName(String name) {
        if (!name.matches("[A-Za-z0-9][A-Za-z0-9 ._-]{0,39}")) {
            return "The name can have up to 40 letters, digits, spaces and . _ - and starts with a letter or digit.";
        }
        String id = idOf(name);
        return TAKEN.contains(id) || List.of("runelite", "hdos").contains(id)
            ? "The launcher already uses this name. Choose another one." : null;
    }

    /** The id in the launcher, also a name in its JavaScript: "My client 2" is myclient2. */
    static String idOf(String name) {
        String id = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return id.matches("[a-z].*") ? id : "client" + id;
    }

    @Override
    public String id() {
        return ClientComponentProvider.ID + "-" + clientId();
    }

    @Override
    public String clientId() {
        return idOf(name);
    }

    @Override
    public String label() {
        return name;
    }

    @Override
    public String description() {
        return "Custom client";
    }

    @Override
    public int order() {
        return 10; // before multi-account
    }

    @Override
    public String rulesetJson() {
        return RulesRepository.loadText(RulesRepository.DEFAULT_RESOURCE);
    }

    @Override
    public boolean engineRules() {
        return true;
    }

    @Override
    public String updateUrl() {
        return ClientComponentProvider.UPDATE_URL;
    }

    @Override
    public String updateKey() {
        return ClientComponentProvider.UPDATE_KEY;
    }

    @Override
    public void prepare() throws Exception {
        String options = String.join("\n",
            "-XX:+DisableAttachMechanism", // keeps other programs out of the client, which has the login
            "--add-opens=java.base/java.lang=ALL-UNNAMED",
            "-Xmx2048m",
            "-Xss2m",
            "-XX:CompileThreshold=1500",
            "-jar",
            Path.of(jar).getFileName().toString()) + "\n";
        Files.write(folder.resolve(ARGUMENTS), options.getBytes(StandardCharsets.US_ASCII));
    }

    @Override
    public Map<String, String> workflowYamls(String clientId, String label, String installDir) {
        return Map.of(clientId + ".yaml",
            Workflow.yaml(label, jar, java.resolve("bin").resolve("javaw.exe").toString(), "@" + ARGUMENTS, folder.toString()));
    }

    /** Without LauncherManaged: the launcher would wait until it has uninstalled the client, which it cannot. */
    @Override
    public List<RegistryEntry> registryEntries() {
        return List.of(new RegistryEntry("HKCU", REGISTRY + name,
            Map.of("InstallLocation", "string:" + folder)));
    }
}
