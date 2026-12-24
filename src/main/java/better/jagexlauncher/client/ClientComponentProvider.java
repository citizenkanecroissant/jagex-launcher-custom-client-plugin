package better.jagexlauncher.client;

import better.jagexlauncher.launcher.core.Answers;
import better.jagexlauncher.launcher.core.ComponentProvider;
import better.jagexlauncher.launcher.core.Question;
import better.jagexlauncher.launcher.core.RulesRepository;
import java.util.List;

/**
 * Adds a client of the user's choice to the Jagex Launcher. This is what the engine finds through META-INF/services. It only asks
 * which client; the engine then adds the {@link Client} that it makes of the answers. README.md explains how they work together.
 */
public final class ClientComponentProvider implements ComponentProvider {

    static final String ID = "custom-client";
    /** Where players get new versions of this plugin, and the public key those are signed with. */
    static final String UPDATE_URL =
        "https://github.com/citizenkanecroissant/jagex-launcher-custom-client-plugin/releases/latest/download/manifest.json";
    static final String UPDATE_KEY =
        "MIIBojANBgkqhkiG9w0BAQEFAAOCAY8AMIIBigKCAYEAp83qSf28dexRUIgiayOGngpGyEqwZH4YUj2Rzgxy5JSPlcEr3oobwZR+"
        + "T9DGQWu73ju5Dg4t6A2BtkixQCDUBWE55NhioG1tlzZ0piXX022X/81J10ugFl5X6IT8ucuSrc3jwH1Ovv3NQGhRiTDFp3m6hU/K"
        + "AVZqWUAtGzLt1WtScExmA6RG0vxlyFUHryXsyFCDHzHWyV/8EPYE4s/Y9kp2LMUSSFbxrxnjzkblTyYT9GC4CUeeU3pv1xDax7Gk"
        + "1+HYC8F/1I0Zru422E0erQmfZKx/IOujFRCmwaqLnL6hxJgXHwLHV6VKvQNSRIEYendgwvLJci0DKj5qo0vC1TsLgQQIFLm0n8OF"
        + "3j2sG1JWZq+9zGl96utGrjVNYdgcuXKxmF0+PRqV/piKvUAFlMqRgj/yEmZFXT6u/qTT3FGtgTM4suKSSy5jAzSCa//kaWUmtIw2"
        + "hjeImRnrQP1oe3w0aIs2hc6MKmzf3JbBqclDAVlErz4p5CyTFr5YI+G/AgMBAAE=";

    private static final String JAR = "client";
    private static final String NAME = "name";

    @Override
    public String id() {
        return ID;
    }

    /** Only used to try the rules on a launcher, without answers. */
    @Override
    public String clientId() {
        return "customclient";
    }

    @Override
    public String label() {
        return "Custom client";
    }

    @Override
    public String description() {
        return "Start a client of your own from the Jagex Launcher";
    }

    @Override
    public List<Question> questions() {
        return List.of(
            Question.file(JAR, "The client's jar. It gets your login, so only choose one that you trust.", "jar"),
            Question.text(NAME, "Its name in the Jagex Launcher. A client that already has this name is replaced.", ""));
    }

    @Override
    public String check(Answers answers) throws Exception {
        String problem = Client.problemWithName(answers.get(NAME));
        return problem != null ? problem : ClientJar.problemWith(java.nio.file.Path.of(answers.get(JAR)));
    }

    @Override
    public ComponentProvider configure(Answers answers) {
        return new Client(answers.get(NAME), answers.get(JAR), answers.folder(), answers.java());
    }

    /** The engine's rules for clients, which every client shares. */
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
        return UPDATE_URL;
    }

    @Override
    public String updateKey() {
        return UPDATE_KEY;
    }
}
