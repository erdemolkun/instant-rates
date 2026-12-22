# Website

The app's rates in a browser: the rates list, the live chart, and the sources, interval and theme
choices, in Turkish or English. It has no alarms.

The rates server serves it at `/`, so it shares the server's address and deploy, and calls
`/v1/rates` without any cross-site setup. It is plain HTML, CSS and JavaScript modules in
`web/public`, with no dependencies and nothing to build; Gradle copies the files into the server.

## Run and test it

```
./gradlew :server:run        # then open http://localhost:8080
cd web && node --test        # unit tests, Node 22 or later
```

After changing a file in `web/public`, restart the server to see it.

## How it works

- **Polling:** it asks the server for all rates every 10 s, or the interval chosen, and only while
  the page is visible. After a failure it waits longer each time, up to a minute, and keeps showing the last
  rates.
- **Chart:** it shows the last 20 intervals. The server keeps no history, so the chart starts
  empty when the page opens. Sell lines are dashed, as in the app.
- **Choices** are saved in the browser.
- **Wide windows** show the list and the chart side by side; phones show one at a time.

## Things to know

- **Copies of the app's data:** the sources, their colours and the texts are written again in
  `rates.js`, `style.css` and `strings.js`. A new source must be added there too.
- **App Check:** the website sends no token. In `monitor` mode it works, but its requests count as
  `missing` in `/health`. In `enforce` mode it would get `401`: before enforcing, add Firebase
  App Check for web (reCAPTCHA Enterprise) to the page.
- **Rate limit:** opening the page takes about 11 of the 120 requests a minute each address may make.
