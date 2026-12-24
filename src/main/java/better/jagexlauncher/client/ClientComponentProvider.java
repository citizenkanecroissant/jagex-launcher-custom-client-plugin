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
    /** The address of a manifest with new versions, and its public key. Empty on purpose: this plugin has no updates. */
    static final String UPDATE_URL = "";
    static final String UPDATE_KEY = "";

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
