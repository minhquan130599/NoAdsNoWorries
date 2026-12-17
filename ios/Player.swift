import SwiftUI
import WebKit

struct WebSurface: UIViewRepresentable {
    let view: WKWebView
    func makeUIView(context: Context) -> WKWebView { view }
    func updateUIView(_ uiView: WKWebView, context: Context) {}
}

@MainActor
final class Studio: NSObject, ObservableObject, WKNavigationDelegate {
    @Published var shelf: Shelf = (try? JSONDecoder().decode(Shelf.self, from: UserDefaults.standard.data(forKey: "shelf") ?? Data())) ?? Shelf() {
        didSet { if let data = try? JSONEncoder().encode(shelf) { UserDefaults.standard.set(data, forKey: "shelf") } }
    }
    @Published var active: Video?
    @Published var mini = false
    @Published var playing = false
    @Published var searching = false
    @Published var message = ""
    @Published var deadline: Date?
    @Published var queue: [Video] = []
    @Published var speed = 1.0
    var hidden: Bool { UserDefaults.standard.bool(forKey: "private") }
    let search = WKWebView(frame: .zero, configuration: Studio.configuration())
    let player = WKWebView(frame: .zero, configuration: Studio.configuration())
    private var observation: NSKeyValueObservation?
    private var sponsorTask: Task<Void,Never>?
    private var ranges: [[Double]] = []
    private var recorded = false
    private var lastPosition = -1
    private var tickBusy = false
    static func configuration() -> WKWebViewConfiguration {
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .nonPersistent()
        config.allowsInlineMediaPlayback = true
        config.allowsPictureInPictureMediaPlayback = true
        return config
    }
    override init() {
        super.init()
        installAdFilter()
        search.navigationDelegate = self
        player.navigationDelegate = self
        observation = search.observe(\.url, options: [.new]) { [weak self] web, _ in
            Task { @MainActor in
                guard let self, self.searching, let url = web.url,
                      let item = Video.parse(url.absoluteString) else { return }
                self.open(item)
            }
        }
    }
    // Scope the rules to third-party web requests. Do not filter first-party video segments.
    private func installAdFilter() {
        let domains = ["doubleclick.net","googlesyndication.com","googleadservices.com"]
        let rules: [[String:Any]] = domains.map { domain in
            let host = domain.replacingOccurrences(of: ".",with: "[.]")
            let trigger: [String:Any] = ["url-filter":"^https?://([^/]+[.])?" + host + "/", "load-type":["third-party"]]
            return ["trigger":trigger,"action":["type":"block"]]
        }
        guard let data = try? JSONSerialization.data(withJSONObject: rules),
              let encoded = String(data:data,encoding:.utf8) else { return }
        WKContentRuleListStore.default().compileContentRuleList(forIdentifier:"NoAdsThirdParty1",encodedContentRuleList:encoded) { [weak self] list, _ in
            guard let self else { return }
            guard let list else { self.message="Không thể khởi tạo bộ lọc quảng cáo web.";return }
            for web in [self.player,self.search] { web.configuration.userContentController.add(list) }
        }
    }
    func navigationAllowed(_ url: URL) -> Bool {
        let h = url.host?.lowercased() ?? ""
        return url.scheme == "https" && (h == "youtube.com" || h.hasSuffix(".youtube.com") || h == "youtu.be")
    }
    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        guard action.targetFrame?.isMainFrame != false, let url = action.request.url else { decisionHandler(.allow); return }
        if webView === search, let item = Video.parse(url.absoluteString) {
            decisionHandler(.cancel)
            open(item)
        } else if navigationAllowed(url) || url.absoluteString == "about:blank" {
            decisionHandler(.allow)
        } else {
            decisionHandler(.cancel)
            message = "Liên kết này cần được mở trong Safari."
        }
    }
    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
        if (error as NSError).code != NSURLErrorCancelled { message = "Không tải được trang. Kiểm tra mạng và thử lại." }
    }
    func submit(_ text: String) {
        let q = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        if let item = Video.parse(q) { open(item); return }
        guard !q.contains("://") else { message = "Hãy nhập liên kết YouTube hợp lệ."; return }
        var c = URLComponents(string: "https://m.youtube.com/results")!
        c.queryItems = [URLQueryItem(name: "search_query", value: q)]
        if let url = c.url {
            mini = active != nil
            searching = true
            search.load(URLRequest(url: url))
        }
    }
    func open(_ item: Video, from items: [Video] = []) {
        if searching { search.stopLoading(); search.pauseAllMediaPlayback(completionHandler: nil) }
        searching = false
        mini = false
        queue = items
        if active?.id == item.id { return }
        active = item
        playing = false
        recorded = false
        lastPosition = -1
        speed = 1
        let offset = hidden ? 0 : shelf.positions[item.id, default: 0]
        var c = URLComponents(url: item.url, resolvingAgainstBaseURL: false)!
        c.host = "m.youtube.com"
        if offset > 0 { c.queryItems?.append(URLQueryItem(name:"t",value:"\(offset)s")) }
        player.load(URLRequest(url: c.url!))
        loadSponsors()
    }
    func clearHistory() {
        recorded = true
        shelf.recent = []
        shelf.positions = [:]
    }
    func close() {
        sponsorTask?.cancel()
        player.pauseAllMediaPlayback(completionHandler: nil)
        player.load(URLRequest(url: URL(string:"about:blank")!))
        playing = false
        active = nil
        deadline = nil
        mini = false
        queue = []
    }
    func loadSponsors() {
        sponsorTask?.cancel()
        ranges = []
        guard UserDefaults.standard.bool(forKey:"sponsor"), let id = active?.id else { return }
        sponsorTask = Task {
            struct Segment: Decodable { let category: String; let actionType: String; let segment: [Double] }
            guard let url = URL(string:"https://sponsor.ajay.app/api/skipSegments?videoID=\(id)&category=sponsor"),
                  let (data, _) = try? await URLSession.shared.data(from:url),
                  let segments = try? JSONDecoder().decode([Segment].self,from:data),
                  !Task.isCancelled, self.active?.id == id else { return }
            self.ranges = segments.filter { $0.category == "sponsor" && $0.actionType == "skip" }.map(\.segment)
                .filter { $0.count == 2 && $0[0] >= 0 && $0[1] > $0[0] && $0[1] < 604800 }
        }
    }
    func step(_ direction: Int) {
        guard let index = queue.firstIndex(where: { $0.id == active?.id }), queue.indices.contains(index + direction) else { return }
        open(queue[index + direction], from: queue)
    }
    func command(_ body: String) {
        player.evaluateJavaScript("(()=>{const v=document.querySelector('video');if(v){\(body)}})()",
                                  completionHandler:nil)
    }
    func tick() async {
        if let end = deadline, end <= Date() { player.pauseAllMediaPlayback(completionHandler:nil); deadline = nil }
        guard !tickBusy, var item = active, !player.isLoading,
              let url = player.url, let page = Video.parse(url.absoluteString) else { return }
        if page.id != item.id {
            item = page; active = page; recorded = false; lastPosition = -1; loadSponsors()
        }
        tickBusy = true
        defer { tickBusy = false }
        let script = "(()=>{const v=document.querySelector('video');return v ? [v.currentTime,v.paused,v.ended,document.title] : []})()"
        guard let data = try? await player.evaluateJavaScript(script) as? [Any], data.count == 4,
              active?.id == item.id, let t = data[0] as? Double, t.isFinite, t >= 0, t < 604800 else { return }
        if let title = data[3] as? String, !title.isEmpty, title != "YouTube", item.title != title {
            item.title = title; active = item
        }
        let running = data[1] as? Bool == false && data[2] as? Bool != true
        if running != playing { playing=running }
        if data[2] as? Bool == true {
            if !hidden && shelf.positions[item.id] != nil { shelf.positions[item.id] = nil }
            if UserDefaults.standard.bool(forKey:"autoplay") { step(1) }
            return
        }
        guard data[1] as? Bool == false else { return }
        if !hidden {
            if !recorded { shelf.log(item); recorded = true }
            if shelf.recent.contains(where:{$0.id==item.id}) && Int(t)/5 != lastPosition { lastPosition = Int(t)/5; shelf.positions[item.id] = Int(t) }
        }
        if let range = ranges.first(where: { $0[0] <= t && t < $0[1] }) {
            command("v.currentTime=\(range[1]);")
        }
    }
}
