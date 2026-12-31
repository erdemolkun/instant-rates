# Rates server

A small server that fetches the rate sources for every phone. The app gets all its rates from it,
in one request, and never calls the sources' sites itself. Alarms stay in the app: it checks the
rates it gets from the server and shows a local notification.

## How it works

- **Fetches on request.** Nothing runs on a timer. When a request arrives, the server refetches
  the sources whose rates are older than 10 s (TCMB: 15 min), waits for them for up to 4 s and
  answers. A slower source answers with its previous rates and catches up for a later request.
  Requests arriving together share one fetch. An idle server does no work, so Cloud Run can shut
  it down and it costs nothing.
- **Failing sources** keep their last rates and are tried again after 20 s, then 40 s, and so on
  up to 5 minutes.
- The code is in `server/`, including the rate sources and their parsing. It shares the rate models
  and the API's format and client with the app through `core/`.
- **The app has no sources of its own.** It asks for `/v1/sources` first, shows and polls what it
  lists, and asks again every hour while on screen. It saves the last list for the next start; a first
  start without the server shows a message and tries again.

## API

| Request | Answer |
|---|---|
| `GET /v1/rates` | The latest rates of every source, as JSON. Sends an `ETag`, a hash of the response, which changes only when a rate changes; a request with that value in `If-None-Match` gets an empty `304`. `Cache-Control: public, max-age=5`. |
| `GET /v1/sources` | The sources the server has rates for, in display order, each with its `id`, `source` (its name in `/v1/rates`), `name` to show, `average`, `enabledByDefault`, `rates` it provides, `color` for the light and dark themes and `website`, its own site. Also with an `ETag`; `Cache-Control: public, max-age=300`. It needs no App Check token. |
| `GET /` | The website, from `web/public` (`docs/web.md`). |
| `GET /health` | Each source's age in seconds and last error, and the App Check counts (below). `200` while at least one source has rates, else `503`. It fetches the sources that are due, like `/v1/rates`. |

Each client address may make 120 requests a minute; beyond that the server answers `429 Too Many
Requests` with a `Retry-After` header. The app polls at most every 3 s, about 20 requests a
minute, so this leaves room for several phones sharing an address on mobile data. It caps what one
caller can cost; it doesn't stop others from reading the rates.

**Firebase App Check** is what limits `/v1/rates` to the genuine app
(`docs/plans/app-check.md`). The app sends a token in the `X-Firebase-AppCheck` header, and the
server checks it according to `APP_CHECK`:

- `off`: ignores tokens.
- `monitor`, as deployed: checks and counts tokens but answers everyone. `/health` shows the
  counts since the server started, e.g. `"appCheck":{"mode":"monitor","valid":12,"invalid":0,"missing":3}`.
- `enforce`: answers only requests with a valid token; others get `401`.

The deploy sets the mode from the `APP_CHECK_MODE` repository variable (Settings → Secrets and
variables → Actions → Variables), `monitor` when it isn't set. To enforce, set it to `enforce`
and run the Deploy server workflow. The website sends no token, so it would stop working; see
`docs/web.md`.

**Adding a source:** write its `RateSource`, add it in `Main.kt`, and describe it in
`SourceCatalog.kt`. Clients get it from `/v1/sources`. Give it an `id` that was never used, because
the app stores ids in alarms and settings.

## Run it on your computer

```
./gradlew :server:run
curl localhost:8080/v1/rates
```

`PORT` changes the port, `FRESH_FOR_SECONDS` the 10 s and `REQUESTS_PER_MINUTE` the 120;
`APP_CHECK` and `FIREBASE_PROJECT_NUMBER` turn on App Check. For example,
`PORT=9000 ./gradlew :server:run`.

The app uses the Cloud Run server below. To try a local server, build the debug app for it:
`./gradlew installDebug -PratesServerUrl=http://10.0.2.2:8080/`, where `10.0.2.2` is this
computer as the emulator sees it. On a phone connected with USB, run
`adb reverse tcp:8080 tcp:8080` and use `http://localhost:8080/`. Build again without the property
to go back to Cloud Run. Release builds only allow `https`.

## Deploy to Google Cloud Run

The **Deploy server** workflow (`.github/workflows/server-deploy.yml`) runs the server's tests,
builds its image, pushes it to Artifact Registry and deploys it to Cloud Run in `europe-west1`
(Belgium). It runs when server, core or website code reaches `develop`, or from the Actions tab. It is skipped until
the setup below is done.

### One-time setup (about 10 minutes)

1. **Create a project.** In the [Google Cloud console](https://console.cloud.google.com), create a
   project, e.g. `instant-rates`. Note its project ID.
2. **Turn on billing** for it (Billing → Link a billing account). A card is needed, but the use
   below stays within the free tier.
3. **Run the setup script.** Open Cloud Shell (the `>_` button at the top of the console), then:
   ```
   git clone https://github.com/erdemolkun/instant-rates.git
   cd instant-rates
   bash server/deploy/setup-gcp.sh YOUR_PROJECT_ID
   ```
   It enables the APIs, creates the image repository, two service accounts and a budget alert of 1 in your billing currency,
   and lets this repository's GitHub workflows deploy without any stored key (Workload Identity
   Federation). It can be run again safely.
4. **Add the variables in GitHub.** The script prints three values. In the repository, open
   Settings → Secrets and variables → Actions → **Variables** and add `GCP_PROJECT_ID`,
   `GCP_WORKLOAD_IDENTITY_PROVIDER` and `GCP_SERVICE_ACCOUNT`. They aren't secrets.
5. **Deploy.** Actions → Deploy server → Run workflow. The run's summary
   shows the server's address, `https://rates-<project number>.europe-west1.run.app`, and its
   health.

The apps use `https://rates-1019368434528.europe-west1.run.app/`. If the server moves, change `ratesServerUrl` in
`gradle.properties` and `RatesServerUrl` in `iosApp/iosApp/Info.plist`.

### Cost

Cloud Run's free tier each month is 2 million requests, 180,000 vCPU-seconds and 360,000
GiB-seconds. The server is billed only while it answers a request, and is limited to one instance.
A phone polling every 10 s all day makes about 260,000 requests a month, so the free tier covers
about 7 phones polling around the clock; real use is far lighter. Beyond it, a million requests
cost about $0.40. Artifact Registry keeps the 3 newest images, about 300 MB, within its free
0.5 GB. The budget alert emails the billing account's admins at half and all of that 1 (USD, EUR, TRY…).

### Things to know

- **Cold start:** after a quiet period the first request starts the server (about 1 s) and fetches
  the sources (about 3 s). Clients bridge that: the app and the website save the last rates they had and show
  them in grey until new ones arrive. Alarms and charts don't use the saved ones.
- **The rate sites see Google's IP addresses.** If a site blocks them, `/health` shows that
  source's error.
- **Logs:** Cloud Run → `rates` → Logs in the console.
