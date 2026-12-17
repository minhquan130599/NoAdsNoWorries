import Foundation
#if canImport(CoreGraphics)
import CoreGraphics
#endif

struct Video: Identifiable, Codable, Equatable {
    let id: String
    var title: String
    var url: URL { URL(string: "https://www.youtube.com/watch?v=\(id)")! }
    static func parse(_ input: String) -> Video? {
        guard let c = URLComponents(string: input.trimmingCharacters(in: .whitespacesAndNewlines)),
              ["https", "http"].contains(c.scheme?.lowercased() ?? ""),
              let host = c.host?.lowercased(), c.user == nil, c.password == nil, c.port == nil,
              ["www.youtube.com","m.youtube.com","youtube.com","music.youtube.com","youtu.be"].contains(host)
        else { return nil }
        let path = c.path.split(separator: "/").map(String.init)
        var value: String?
        if host == "youtu.be" {
            if path.count == 1 { value = path[0] }
        } else if c.path == "/watch" {
            value = c.queryItems?.first { $0.name == "v" }?.value
        } else if path.count == 2 && ["shorts","live","embed"].contains(path[0]) {
            value = path[1]
        }
        guard let id = value, id.utf8.count == 11,
              id.range(of: "^[a-zA-Z0-9_-]{11}$", options: .regularExpression) != nil else { return nil }
        return Video(id: id, title: "YouTube · " + id)
    }
}
struct Shelf: Codable {
    var saved: [Video] = []
    var recent: [Video] = []
    var lists: [String:[Video]] = [:]
    var positions: [String:Int] = [:]
    mutating func log(_ video: Video) {
        recent.removeAll { $0.id == video.id }
        recent.insert(video, at: 0)
        if recent.count > 60 { positions.removeValue(forKey: recent.removeLast().id) }
    }
    mutating func toggle(_ video: Video, inList name: String? = nil) {
        var items = name.map { lists[$0] ?? [] } ?? saved
        if items.contains(where: { $0.id == video.id }) { items.removeAll { $0.id == video.id } }
        else { items.insert(video, at: 0) }
        if let name { lists[name] = items } else { saved = items }
    }
}

extension Shelf {
    func picks(privateMode: Bool) -> [Video] {
        guard !privateMode && !recent.isEmpty else { return [] }
        let skip: Set<String> = ["youtube","video","official","music","the","and","feat"]
        func words(_ title: String) -> Set<String> {
            Set(title.lowercased().split { !$0.isLetter && !$0.isNumber }.map(String.init)
                .filter { $0.count > 2 && !skip.contains($0) })
        }
        var weights = [String:Int]()
        for (i,v) in recent.prefix(20).enumerated() {
            for w in words(v.title) { weights[w,default:0] += 20-i }
        }
        var seen = Set(recent.map(\.id))
        var ranked = [(Video,Int)]()
        for item in saved + lists.keys.sorted().flatMap({ lists[$0] ?? [] }) where seen.insert(item.id).inserted {
            let score = words(item.title).reduce(0) { $0 + weights[$1,default:0] }
            if score > 0 { ranked.append((item,score)) }
        }
        return ranked.sorted { $0.1 > $1.1 }.prefix(6).map { $0.0 }
    }
}

/// Only reserve vertical drags beginning inside the inline video, not the page around it.
enum FocusSwipe {
    static func accepts(start: CGPoint, in video: CGRect, velocity: CGPoint) -> Bool {
        guard video.width > 0, video.height > 64, start.y >= max(24, video.minY + 16),
              start.y < video.maxY - 44, velocity.y > abs(velocity.x) * 1.25 else { return false }
        return (0.38...0.62).contains((start.x - video.minX) / video.width)
    }
    static func finish(dx: CGFloat, dy: CGFloat, height: CGFloat, exiting: Bool) -> Bool {
        let required = min(86, max(42, height * 0.22))
        let distance = exiting ? -dy : dy
        return distance >= required && distance > abs(dx) * 1.25
    }
}
