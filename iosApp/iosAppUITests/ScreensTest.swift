import XCTest

/// Goes through the app's screens as a user does, in English and Turkish, and keeps a picture of each.
///
/// .github/scripts/ios-app-check.sh runs it in a simulator of its own and saves the pictures. It changes the theme
/// and removes an alarm, so don't run it from Xcode in a simulator whose alarms you want to keep.
@MainActor
final class ScreensTest: XCTestCase {

    private lazy var app = XCUIApplication()
    private var language = ""
    private var texts: [String: String] = [:]
    private var pictures = 0

    func testEnglish() throws {
        try start(language: "en", region: "en_US", texts: "values")
        try goThroughScreens()
        goThroughDarkScreens()
    }

    func testTurkish() throws {
        try start(language: "tr", region: "tr_TR", texts: "values-tr")
        try goThroughScreens()
    }

    private func start(language: String, region: String, texts folder: String) throws {
        continueAfterFailure = false
        self.language = language
        texts = try readTexts(folder)
        app.launchArguments = ["-AppleLanguages", "(\(language))", "-AppleLocale", region]
        app.launch()
        waitFor(text("menu"), seconds: 60)
    }

    private func goThroughScreens() throws {
        let hasRates = rate.waitForExistence(timeout: 60)
        takePicture("rates")
        // The script knows whether the server is down, and fails if it isn't.
        try XCTSkipUnless(hasRates, "No rates, so there is no chart and nothing to set an alarm for")

        openMenu()
        takePicture("menu")
        tap(text("about"))
        waitFor(text("rate_sources"))
        takePicture("about")
        tap(text("back"))

        openDollarChart()
        takePicture("chart")
        tap(text("time_interval"))
        waitFor(text("select_time_interval"))
        takePicture("interval")
        tap(text("dismiss"))
        waitUntilGone(text("select_time_interval"))
        tap(text("sources"))
        waitFor(text("select_sources"))
        takePicture("sources")
        tap(text("dismiss"))
        waitUntilGone(text("select_sources"))
        tap(text("back"))

        addAlarm()
        openMenu()
        tap(text("alarms"))
        waitUntilGone(text("graph_types"))
        waitFor(text("use_alarms"))
        takePicture("alarms")
        removeAlarm()
        tap(text("back"))

        openMenu()
        tap(text("theme"))
        waitFor(text("theme_system"))
        takePicture("theme")
        tap(text("ok"))
        waitUntilGone(text("theme_system"))
    }

    private func goThroughDarkScreens() {
        openMenu()
        tap(text("theme"))
        tap(text("theme_dark"))
        takePicture("dark-theme")
        tap(text("ok"))
        waitUntilGone(text("theme_system"))
        takePicture("dark-rates")
        openDollarChart()
        takePicture("dark-chart")
        tap(text("back"))
        // The app keeps the theme, and the next test starts with the usual one.
        openMenu()
        tap(text("theme"))
        tap(text("theme_system"))
        tap(text("ok"))
    }

    private func openMenu() {
        tap(text("menu"))
        waitFor(text("graph_types"))
    }

    private func openDollarChart() {
        let title = text("dollar_tl_graph")
        tap(text("show_graph").replacingOccurrences(of: "%1$s", with: title))
        waitFor(title)
        // A new chart is empty: give it some rates to draw.
        sleep(20)
    }

    /// A long press on a rate opens the dialog with that rate filled in, so nothing needs typing.
    private func addAlarm() {
        waitFor(text("menu"))
        sleep(1)
        middle(of: rate).press(forDuration: 1.5)
        waitFor(text("enter_value"))
        takePicture("add-alarm")
        tap(text("add"))
        // iOS asks for the permission to show notifications, in its own language, and only the first time.
        let allow = XCUIApplication(bundleIdentifier: "com.apple.springboard").buttons["Allow"]
        if allow.waitForExistence(timeout: 5) { allow.tap() }
        waitUntilGone(text("enter_value"))
    }

    private func removeAlarm() {
        let row = middle(of: rate).screenPoint
        let width = app.frame.width
        point(x: width * 0.6, y: row.y).press(forDuration: 0.05, thenDragTo: point(x: width * 0.2, y: row.y))
        waitFor(text("remove"))
        takePicture("remove-alarm")
        tap(text("remove"))
        waitFor(text("have_no_alarms"))
        takePicture("no-alarms")
    }

    // MARK: - Finding and touching

    /// The first rate in lira on screen: a card, or an alarm.
    private var rate: XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label MATCHES %@", "(?s).*[0-9] TL.*")).firstMatch
    }

    private func element(_ label: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
    }

    private func waitFor(_ label: String, seconds: TimeInterval = 15, file: StaticString = #filePath, line: UInt = #line) {
        if element(label).waitForExistence(timeout: seconds) { return }
        XCTFail("\"\(label)\" isn't on the screen, which has: \(labelsOnScreen())", file: file, line: line)
    }

    private func waitUntilGone(_ label: String, file: StaticString = #filePath, line: UInt = #line) {
        let gone = XCTNSPredicateExpectation(predicate: NSPredicate(format: "exists == false"), object: element(label))
        if XCTWaiter().wait(for: [gone], timeout: 15) == .completed { return }
        XCTFail("\"\(label)\" is still on the screen, which has: \(labelsOnScreen())", file: file, line: line)
    }

    private func tap(_ label: String, file: StaticString = #filePath, line: UInt = #line) {
        waitFor(label, file: file, line: line)
        // Until what it's on has stopped moving.
        sleep(1)
        middle(of: element(label)).tap()
    }

    private func middle(of element: XCUIElement) -> XCUICoordinate {
        element.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
    }

    private func point(x: CGFloat, y: CGFloat) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: .zero).withOffset(CGVector(dx: x, dy: y))
    }

    // MARK: - Pictures and texts

    private func takePicture(_ name: String) {
        // Until dialogs and screens have stopped moving.
        sleep(2)
        pictures += 1
        let picture = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        picture.name = String(format: "%@-%02d-%@", language, pictures, name)
        picture.lifetime = .keepAlways
        add(picture)
        // So that the log alone tells what the picture shows.
        print("Picture \(picture.name ?? name): \(labelsOnScreen())")
    }

    private func labelsOnScreen() -> String {
        let tree = app.debugDescription
        let label = try? NSRegularExpression(pattern: "label: '([^']*)'")
        let matches = label?.matches(in: tree, range: NSRange(tree.startIndex..., in: tree)) ?? []
        return matches.compactMap { Range($0.range(at: 1), in: tree).map { String(tree[$0]) } }.joined(separator: " | ")
    }

    private func text(_ name: String) -> String {
        guard let text = texts[name] else {
            XCTFail("The app has no text \(name)")
            return name
        }
        return text
    }

    /// The app's own texts, from the folder in ui/ that the project copies into this test.
    private func readTexts(_ folder: String) throws -> [String: String] {
        let file = try XCTUnwrap(Bundle(for: Self.self).url(forResource: "strings", withExtension: "xml", subdirectory: "composeResources/\(folder)"))
        let xml = try String(contentsOf: file, encoding: .utf8)
        let string = try NSRegularExpression(pattern: "<string name=\"([^\"]+)\">([^<]*)</string>")
        var texts: [String: String] = [:]
        for match in string.matches(in: xml, range: NSRange(xml.startIndex..., in: xml)) {
            if let name = Range(match.range(at: 1), in: xml), let text = Range(match.range(at: 2), in: xml) {
                texts[String(xml[name])] = String(xml[text])
            }
        }
        return texts
    }
}
