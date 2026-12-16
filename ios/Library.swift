import Foundation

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
