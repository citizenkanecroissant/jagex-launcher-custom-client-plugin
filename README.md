# Jagex Launcher Custom Client Plugin

Adds a client of your own to the Jagex Launcher. You choose the client's jar and a name in the installer. The client is then in
the launcher's **Game client** list and starts with your login.

| Repository | What it is |
|---|---|
| [`jagex-launcher-patching-engine`](https://github.com/citizenkanecroissant/jagex-launcher-patching-engine) | The engine, which changes the launcher, and the installer for all plugins |
| **This one** | The plugin that adds clients |
| [`jagex-launcher-multiaccount-plugin`](https://github.com/citizenkanecroissant/jagex-launcher-multiaccount-plugin) | The plugin for switching between accounts. Not needed here |

> Not made or approved by Jagex. It changes the Jagex Launcher on your PC, which Jagex's
> [licence](https://legal.jagex.com/docs/terms/eula) does not allow, so using it is at your own risk. Jagex also has a list of approved
> clients: playing with another one can [break its rules](https://legal.jagex.com/docs/rules/macro-and-client-features-not-permitted) and cost you your account.

- [Use it](#use-it)
- [How it works](#how-it-works)
- [Build it](#build-it)
- [Project layout](#project-layout)
- [When the Jagex Launcher updates](#when-the-jagex-launcher-updates)
- [Git, builds and releases](#git-builds-and-releases)
- [Report a problem](#report-a-problem)

## Use it

1. Download [the installer](https://github.com/citizenkanecroissant/jagex-launcher-patching-engine/releases/latest/download/BetterJagexLauncherSetup.exe).
2. Close the launcher, run the installer and tick **Custom client**. It asks for the client's jar and a name.
3. Open the Jagex Launcher, pick that name and press **Play**.

The installer then lists your client by its name, here "Test":

![The installer, with the client Test ticked under Installed, and Multi-account under Available](docs/images/installer.png)

| | |
|---|---|
| The jar | It must have everything in it, name its main class (`Main-Class`) and run on Java 11, which the installer brings |
| Another client | Run the installer again. Tick **Custom client** again and give another name |
| A new version of your client | The same, with the same name: it replaces the jar. Nothing else updates the jar |
| Remove a client | Run the installer again and untick it. It also deletes what the client saved in its own folder |

**The client gets your login.** Only choose a jar that you trust.

## How it works

The plugin has no code that changes the launcher. It tells the engine what a client needs:

| Class | What it does |
|---|---|
| `ClientComponentProvider` | What the engine finds. It asks two questions, for the jar and the name, and checks the answers |
| `Client` | Made of those answers: one client in the launcher, with its id, files, launch steps and registry entry |
| `ClientJar` | Looks whether a jar can be started |
| `Workflow` | Writes `<id>.yaml`: how the launcher finds and starts the client |

The id is the name in small letters, with only its letters and digits: "My client" is `myclient`. When it starts with a digit,
`client` comes before it. For the engine it is `custom-client-myclient`. Two names with the same id, such as "My client" and
"My-client", are the same client: the second replaces the first.

| Where | What |
|---|---|
| `%LOCALAPPDATA%\Better Jagex Launcher\plugins\custom-client-<id>` | `client.jar`, the engine's copy of your jar, and `client.args`, the options for Java |
| `HKCU\SOFTWARE\Jagex\JagexLauncher\<name>` | The folder of the client |
| `JagexLauncher.exe` | The client in the list, and its launch steps |

The launcher runs `javaw.exe @client.args` in that folder, with the login in `JX_...` environment variables. There is no
shortcut: started on its own, the client would have no login.

The page of the launcher is changed with the engine's own rules for clients, so a fix of those rules also repairs every client.

## Build it

You need Windows, JDK 21 or newer, and the engine in your local Maven repository. The build uses the newest version that is there.
Repeat this when the engine changes:

```powershell
cd ..\jagex-launcher-patching-engine
.\mvnw.cmd clean install
```

| Command | Result |
|---|---|
| `.\mvnw.cmd verify` | The plugin, `target/custom-client-plugin-<version>.jar`, and all tests |
| `.\mvnw.cmd package -PplaceholderClient` | Also a test client, `target/custom-client-plugin-<version>-placeholder.jar`. It shows whether it got a login, and the values when you tick a box. Do not share those |

The test client, started by the launcher with a login:

![The test client: the session was received, and three of the five values are there](docs/images/test-client.png)

| Option | |
|---|---|
| `-DtestLauncher` | The launcher for the tests: `production`, the newest, or for example `production-last`. Downloaded from Jagex if needed |
| `-DskipLauncherTests` | Skips the tests: they all need a launcher |

The tests add clients to a copy of the launcher, start one as the launcher does, and remove them. The launcher on this PC is not
changed. Meanwhile, the test clients have an entry in your registry.

## Project layout

| File | What it is |
|---|---|
| `src/main/java/` | The classes above |
| `src/test/java/.../ClientCheck.java` | The tests |
| `src/test/java/.../PlaceholderClient.java` | The test client |

## When the Jagex Launcher updates

An update replaces `JagexLauncher.exe`. The engine adds the clients to the new launcher while the update screen shows. The engine's
[`UPDATE_FLOW.md`](https://github.com/citizenkanecroissant/jagex-launcher-patching-engine/blob/main/docs/UPDATE_FLOW.md) describes how.

If the rules do not fit the new launcher, it starts without the clients, and a notification says so. They come back when the engine
has rules that fit, from its own updates or from a newer installer.

The engine also downloads newer versions of this plugin, from `UPDATE_URL` in `ClientComponentProvider`. It only accepts them with a
signature that fits `UPDATE_KEY`. Your clients keep their jar and name. A client that was added with version 0.0.1 gets no updates
until you run the installer again.

## Git, builds and releases

A change goes to a branch, then to a pull request, and then to `main`. The engine's
[`CONTRIBUTING.md`](https://github.com/citizenkanecroissant/jagex-launcher-patching-engine/blob/main/CONTRIBUTING.md) describes this;
it is the same here.

| Workflow | When | What it does |
|---|---|---|
| `build.yml` | Pull requests and `main`, unless only texts (`.md`) changed; any branch by hand | Builds the plugin and runs all tests, with the engine branch of the same name if there is one, else its `main` |
| `release.yml` | By hand | Makes a signed draft release of the plugin, tested on the current and the previous launcher |

Raise `version` in `pom.xml` before a release; see
[Make a release](https://github.com/citizenkanecroissant/jagex-launcher-patching-engine/blob/main/docs/RULESET_RELEASE.md#4-make-a-release).

To try a version without a release, put its jar in a folder `plugins` next to the installer; see
[Try plugins on your own PC](https://github.com/citizenkanecroissant/jagex-launcher-patching-engine#try-plugins-on-your-own-pc).

The workflows use the engine's repository of the same owner, or the one in the Actions variable `ENGINE_REPOSITORY`. If that one is
private, it needs the Actions secret `ENGINE_READ_TOKEN`; see the start of `build.yml`.

## Report a problem

Open an issue on GitHub. Say which launcher version you have and what you did, and add the lines of the log that are about it.
**Never post session values (`JX_...`), account ids, or screenshots and logs that show them:** they give access to an account.

## Licence

The [Unlicense](LICENSE): do with it what you want. It does not cover what is not ours:

- `mvnw` and `mvnw.cmd` come from Apache Maven, under the Apache License 2.0.
- The Jagex Launcher belongs to Jagex, also the short pieces of its launch steps in `Workflow`.
