# From a change to a release

How a change gets into the app, and how the app is released. Blue steps are started by a person; the others
run by themselves.

```mermaid
flowchart TD
    subgraph build [Build a change]
        branch[Start a branch] --> code[Write and test]
        code --> pr[Open a pull request]
        pr --> ci{Android CI}
        ci -- fails --> code
        ci -- passes --> merge[Merge into develop]
    end

    subgraph check [Check develop]
        ci2{Android CI again}
        ios[iOS tests, iOS app and Mac package, on a Mac]
        deploy[Deploy the server and website]
    end

    subgraph release [Release]
        profile[Refresh the start-up profile]
        start[Start the Release workflow]
        github[GitHub release]
        mac[Mac package, added to it]
        page[Project page]
        devices[Try it on real devices]
        profile -. optional .-> start
        start --> github --> page --> devices
        github --> mac --> devices
    end

    merge -- always --> ci2
    merge -- if shared, iOS or build files changed --> ios
    merge -- if its code changed --> deploy
    ci2 -- must pass --> start
    devices -- next change --> branch

    classDef person fill:#0b57d0,stroke:#0b57d0,color:#fff
    class branch,code,pr,merge,profile,start,devices person
```

## Build a change

1. Start a branch from `develop`: `feature/<topic>`, or `fix/<topic>` for a fix.
2. Write the change and its tests, and run the checks that [AGENTS.md](../AGENTS.md) lists. After a deliberate change to a
   screen, update its screenshots ([testing.md](testing.md)). A change that users notice gets a line in `CHANGELOG.md`.
3. Open a pull request to `develop`. **Android CI** runs the tests, the screenshot comparison and lint, compiles the
   shared code for iOS, and launches and tests both APKs.
   When only `web/`, `docs/`, `assets/` or Markdown files changed, it only tests the website and the server, and skips
   the rest (`.github/scripts/needs-android-checks.sh`).
4. When it passes, merge with a merge commit. Pull requests don't wait for the iOS tests.

## Check develop

A merge starts up to three workflows:

| Workflow | Runs when | What it does |
|---|---|---|
| Android CI | Always, but with light checks when only the website or documents changed | The same checks again, on `develop`. It also builds the app bundle for Google Play. |
| iOS | Shared code, `iosApp/`, `desktopApp/` or the build changed | Runs the tests in a simulator, goes through the iOS app's screens, and builds and starts the Mac package. |
| Deploy server | The server, `web/`, `core/` or the build changed | Tests the server, deploys it with the website to Cloud Run, and checks that it answers. |

If the iOS workflow fails, fix it in a pull request of its own. If GitHub had no Mac free, start it again once.

## Release

1. If the screens or libraries changed a lot, run the **Baseline profile** workflow first and merge the pull request
   it opens.
2. Raise the version in `gradle.properties` and add its section to `CHANGELOG.md`, in a pull request.
3. When Android CI has passed on `develop`, start the **Release** workflow by hand. It refuses a commit that hasn't
   passed, a version that is already released, and one without a changelog section.
4. It tags the commit and publishes the GitHub release, with the APK and the screenshots of the Android and iOS
   apps. A job of its own adds the Mac package, some minutes later or when GitHub has a Mac free. Then it copies the
   Android screenshots to the [project page](https://erdemolkun.github.io/instant-rates/).

[releasing.md](releasing.md) has the details, such as how the APK is signed.

Google Play isn't part of this: the app isn't there yet, and no workflow uploads the app bundle. The iOS app isn't released yet.
