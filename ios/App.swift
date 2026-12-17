import SwiftUI
import WebKit
import UIKit

@main
struct NoAdsApp: App {
    var body: some Scene { WindowGroup { Home().preferredColorScheme(.dark) } }
}
enum Skin: String, CaseIterable {
    case aurora = "Cực quang", ocean = "Đại dương", rose = "Anh đào", sunset = "Hoàng hôn", jade = "Ngọc bích", carbon = "Than chì"
    var colors: [Color] {
        switch self {
        case .aurora: return [.purple,.blue,.cyan]
        case .ocean: return [.blue,.teal,.cyan]
        case .rose: return [.purple,.pink,.red]
        case .sunset: return [.red,.orange,.yellow]
        case .jade: return [.teal,.green,.mint]
        case .carbon: return [.black,.gray,.white]
        }
    }
}
struct Glass: ViewModifier {
    @AppStorage("reduced") var reduced = false
    func body(content: Content) -> some View {
        content.padding(14).background(reduced ? AnyShapeStyle(Color(white:0.12)) : AnyShapeStyle(Material.ultraThinMaterial), in: RoundedRectangle(cornerRadius:23))
            .overlay(RoundedRectangle(cornerRadius:23).stroke(LinearGradient(colors:[.white.opacity(0.7),.clear,.white.opacity(0.28)],startPoint:.topLeading,endPoint:.bottomTrailing)))
    }
}
struct Home: View {
    @StateObject private var model = Studio()
    @AppStorage("skin") private var skin = Skin.aurora
    @AppStorage("private") private var hidden = false
    @AppStorage("reduced") private var reduced = false
    @AppStorage("sponsor") private var sponsor = false
    @AppStorage("autoplay") private var autoplay = false
    @State private var tab = 0
    @State private var query = ""
    @State private var playlist = ""
    @State private var creating = false
    @State private var clearing = false
    @State private var section = "Đã lưu"
    @FocusState private var focus: Bool
    private let tabs = ["Khám phá","Thư viện","Cài đặt"]
    @AppStorage("dynamic") private var dynamic = true
    @State private var album: UIImage?
    @State private var hue: Color?
    @State private var music = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    private var accent: Color { dynamic ? (hue ?? skin.colors[2]) : skin.colors[2] }
    private var glow: Color { dynamic ? (hue ?? skin.colors[0]) : skin.colors[0] }
    var body: some View {
        ZStack {
            LinearGradient(colors:[glow.opacity(0.6),.black,skin.colors[1].opacity(0.6)], startPoint:.topTrailing,endPoint:.bottomLeading).ignoresSafeArea()
            Color.black.opacity(model.onlyVideo ? 1 : Double(model.pull)).ignoresSafeArea()
            GeometryReader { geo in
                VStack(spacing:10) {
                    if model.active == nil || model.mini {
                        HStack {
                            Image(systemName:"play.circle.fill").foregroundStyle(accent)
                            Text("NoAdsNoWorries").font(.title3.bold())
                            Spacer()
                            if hidden { Image(systemName:"eye.slash") }
                        }
                        if tab == 0 { explore }
                        else if tab == 1 { library }
                        else { settings }
                    }
                    if let item = model.active {
                        if !model.onlyVideo {
                            HStack {
                                Button { model.mini.toggle() } label: { Image(systemName:model.mini ? "chevron.up":"chevron.down").padding(8) }.accessibilityLabel(model.mini ? "Mở rộng":"Thu nhỏ")
                                Text(item.title).font(.subheadline.bold()).lineLimit(1)
                                Spacer()
                                Button { model.shelf.toggle(item) } label: {
                                    Image(systemName:model.shelf.saved.contains(where:{$0.id==item.id}) ? "bookmark.fill":"bookmark")
                                }.accessibilityLabel("Lưu video")
                                Button { model.close() } label: { Image(systemName:"xmark").padding(8) }.accessibilityLabel("Đóng video")
                            }
                            if !model.mini && music && geo.size.height > 500 {
                                Disc(art:album, accent:accent, playing:model.playing)
                                    .frame(height:min(geo.size.height*0.22,158))
                            }
                        }
                        WebSurface(view:model.player)
                            .frame(height:model.mini ? min(geo.size.height*0.26,185) : nil)
                            .clipShape(RoundedRectangle(cornerRadius: model.onlyVideo ? 0 : 18))
                            .allowsHitTesting(!model.onlyVideo)
                            .overlay {
                                if model.onlyVideo { FocusControls(model: model) }
                            }
                            .offset(y: reduceMotion ? 0 : model.pull * min(geo.size.height * 0.15, 90))
                            .zIndex(1)
                        if !model.mini && !model.onlyVideo { controls(item).opacity(1 - Double(model.pull)) }
                    }
                    if model.active == nil || model.mini {
                        HStack {
                            ForEach(tabs.indices,id:\.self) { i in
                                Button { focus=false; tab=i } label: {
                                    Label(tabs[i],systemImage:["magnifyingglass","books.vertical","slider.horizontal.3"][i])
                                        .font(.caption.bold()).lineLimit(1).minimumScaleFactor(0.75)
                                        .padding(.vertical,9).frame(maxWidth:.infinity)
                                        .background(i == tab ? accent.opacity(0.22) : .clear,in:Capsule())
                                }.foregroundStyle(i == tab ? accent : .white)
                            }
                        }.modifier(Glass())
                    }
                }.frame(maxHeight:.infinity,alignment:.top)
            }
            .padding(.horizontal, model.onlyVideo ? 0 : 14)
            .padding(.vertical, model.onlyVideo ? 0 : 6)
            .ignoresSafeArea(.container, edges: model.onlyVideo ? .all : [])
        }.tint(accent)
        .statusBarHidden(model.onlyVideo)
        .persistentSystemOverlays(model.onlyVideo ? .hidden : .automatic)
        .animation(reduceMotion ? nil : .easeInOut(duration:0.22), value:model.onlyVideo)
        .animation(.easeInOut(duration:0.35),value:accent)
        .animation(.easeInOut(duration:0.25),value:music)
        .animation(.easeInOut(duration:0.25),value:model.mini)
        .task(id:model.active?.id) { await cover(model.active?.id) }
        .task { while !Task.isCancelled { await model.tick(); try? await Task.sleep(nanoseconds:750_000_000) } }
        .alert("Danh sách mới",isPresented:$creating) {
            TextField("Tên danh sách",text:$playlist)
            Button("Tạo") {
                let name=String(playlist.trimmingCharacters(in:.whitespacesAndNewlines).prefix(48))
                if !name.isEmpty && !["Đã lưu","Lịch sử"].contains(name) && model.shelf.lists[name] == nil { model.shelf.lists[name]=model.active.map{[$0]} ?? [];section=name }
                playlist=""
            }
            Button("Hủy",role:.cancel){}
        }
        .alert("Thông báo", isPresented:Binding(get:{!model.message.isEmpty},set:{if !$0 {model.message=""}})) { Button("Đóng"){} } message: { Text(model.message) }
    }
    @MainActor private func cover(_ id:String?) async {
        album=nil
        hue=nil
        guard let id, let url=URL(string:"https://i.ytimg.com/vi/\(id)/mqdefault.jpg"),
            let (data,_) = try? await URLSession.shared.data(from:url),
            !Task.isCancelled,model.active?.id == id,let image=UIImage(data:data) else {return}
        album=image
        var pixel=[UInt8](repeating:0,count:4)
        guard let cg=image.cgImage else {return}
        pixel.withUnsafeMutableBytes { ptr in
            let ctx=CGContext(data:ptr.baseAddress,width:1,height:1,bitsPerComponent:8,bytesPerRow:4,space:CGColorSpaceCreateDeviceRGB(),bitmapInfo:CGImageAlphaInfo.premultipliedLast.rawValue)
            ctx?.interpolationQuality = .high
            ctx?.draw(cg,in:CGRect(x:0,y:0,width:1,height:1))
        }
        var h: CGFloat=0, sat: CGFloat=0
        UIColor(red:CGFloat(pixel[0])/255,green:CGFloat(pixel[1])/255,blue:CGFloat(pixel[2])/255,alpha:1).getHue(&h,saturation:&sat,brightness:nil,alpha:nil)
        if sat>0.06 { hue=Color(hue:Double(h),saturation:0.53,brightness:1) }
    }
    private var explore: some View {
        VStack {
            HStack {
                TextField("Tìm video hoặc dán link",text:$query,prompt:Text("Tìm video hoặc dán link").foregroundColor(.white.opacity(0.78))).focused($focus).submitLabel(.search).onSubmit{model.submit(query)}
                Button { focus=false;model.submit(query) } label: { Image(systemName:"arrow.right.circle.fill").font(.title2) }.accessibilityLabel("Tìm kiếm")
                if model.searching { Button("Xong"){ model.search.pauseAllMediaPlayback(completionHandler:nil);model.searching=false;query="" } }
            }.modifier(Glass())
            if model.searching { WebSurface(view:model.search).clipShape(RoundedRectangle(cornerRadius:20)) }
            else {
                ScrollView {
                    VStack(alignment:.leading,spacing:14){
                        Button {
                            query="Nhạc Lofi Việt thư giãn"
                            model.submit(query)
                        } label: { FeatureCover(skin:skin) }.buttonStyle(.plain)
                        let picks = model.shelf.picks(privateMode:hidden)
                        if !picks.isEmpty {
                            Text("Dành cho bạn").font(.headline)
                            rows(picks)
                        }
                        Text("Theo chủ đề").font(.title2.bold())
                        LazyVGrid(columns:[GridItem(.flexible()),GridItem(.flexible())],spacing:12){
                            ForEach(Topic.allCases,id:\.self){ topic in
                                Button { query=topic.rawValue;model.submit(query) } label: {
                                    TopicCard(topic:topic)
                                }.buttonStyle(.plain)
                            }
                        }
                        if !hidden && !model.shelf.recent.isEmpty {
                            Text("Xem tiếp").font(.headline)
                            rows(Array(model.shelf.recent.prefix(5)))
                        }
                    }
                }
            }
        }
    }
    private func rows(_ videos:[Video]) -> some View {
        ForEach(videos){ item in
            Button { model.open(item,from:videos) } label: {
                HStack { Image(systemName:"play.fill");Text(item.title).lineLimit(2);Spacer() }.frame(maxWidth:.infinity,alignment:.leading).modifier(Glass())
            }.foregroundStyle(.white)
        }
    }
    private var library: some View {
        ScrollView {
            VStack(alignment:.leading,spacing:12){
                HStack {
                    Menu(section) {
                        ForEach(["Đã lưu","Lịch sử"]+model.shelf.lists.keys.sorted(),id:\.self){name in Button(name){section=name}}
                    }
                    Spacer()
                    Button("Tạo danh sách"){creating=true}
                }.modifier(Glass())
                let items = section == "Đã lưu" ? model.shelf.saved : section == "Lịch sử" ? model.shelf.recent : model.shelf.lists[section] ?? []
                if items.isEmpty { Text("Chưa có video").padding() }
                rows(items)
                if section == "Lịch sử" { Button("Xóa lịch sử",role:.destructive){clearing=true} }
                else if model.shelf.lists[section] != nil { Button("Xóa danh sách",role:.destructive){clearing=true} }
            }
        }.confirmationDialog("Xác nhận xóa?",isPresented:$clearing) {
            Button("Xóa",role:.destructive){
                if section=="Lịch sử" { model.clearHistory() }
                else { model.shelf.lists[section]=nil; section="Đã lưu" }
            }
        }
    }
    private func controls(_ item:Video) -> some View {
        ScrollView(.horizontal,showsIndicators:false){
            HStack(spacing:18){
                Button("Chỉ xem") { model.enterFocus() }
                Button(music ? "Ẩn đĩa" : "Đĩa nhạc"){music.toggle()}
                Button("Tải lại"){model.player.reload()}
                Button("−10s"){ model.command("v.currentTime=Math.max(0,v.currentTime-10)") }
                Button("＋10s"){ model.command("v.currentTime+=10") }
                Menu(String(format:"%g×",model.speed)){
                    ForEach([0.25,0.5,0.75,1,1.25,1.5,1.75,2,2.5,3],id:\.self){ r in
                        Button(String(format:"%g×",r)){ model.speed=r;model.command("v.playbackRate=\(r)") }
                    }
                }
                if model.queue.count>1 { Button("Trước"){model.step(-1)};Button("Tiếp"){model.step(1)} }
                Menu("Danh sách"){
                    Button("Tạo mới và thêm"){creating=true}
                    ForEach(model.shelf.lists.keys.sorted(),id:\.self){name in
                        Button((model.shelf.lists[name]?.contains(where:{$0.id==item.id}) == true ? "Bỏ khỏi " : "Thêm vào ")+name){model.shelf.toggle(item,inList:name)}
                    }
                }
                Menu(model.deadline == nil ? "Hẹn giờ":"Đã hẹn"){
                    ForEach([15,30,45,60],id:\.self){n in Button("\(n) phút"){model.deadline=Date().addingTimeInterval(Double(n*60))}}
                    Button("Tắt"){model.deadline=nil}
                }
                Link("Mở ngoài",destination:item.url)
            }.padding(10)
        }.fixedSize(horizontal:false,vertical:true)
    }
    private var settings: some View {
        ScrollView {
            VStack(alignment:.leading,spacing:16){
                Text("Liquid Glass").font(.title2.bold())
                LazyVGrid(columns:[GridItem(.flexible()),GridItem(.flexible())]){
                    ForEach(Skin.allCases,id:\.self){ s in
                        Button{skin=s}label:{
                            HStack{Text(s.rawValue);if skin==s{Image(systemName:"checkmark.circle.fill")}}
                                .font(.subheadline.bold()).frame(maxWidth:.infinity,minHeight:66)
                                .background(LinearGradient(colors:s.colors.map{$0.opacity(0.6)},startPoint:.topLeading,endPoint:.bottomTrailing),in:RoundedRectangle(cornerRadius:19))
                        }.foregroundStyle(.white)
                    }
                }
                VStack(spacing:15){
                    Toggle("Dynamic Glass",isOn:$dynamic)
                    Toggle("Giảm độ trong suốt",isOn:$reduced)
                    Toggle("Không lưu lịch sử trong app",isOn:$hidden)
                    Toggle("Tự phát trong danh sách",isOn:$autoplay)
                    Toggle("SponsorBlock",isOn:$sponsor).onChange(of:sponsor){ _ in model.loadSponsors() }
                    Text("Bộ lọc web giới hạn yêu cầu tới một số mạng quảng cáo bên thứ ba. SponsorBlock gửi mã video tới sponsor.ajay.app để tua qua phần tài trợ được đánh dấu. Trình phát web YouTube có thể hiển thị quảng cáo.").font(.footnote)
                }.modifier(Glass())
                Link("Kiểm tra bản mới",destination:URL(string:"https://github.com/minhquan130599/NoAdsNoWorries/releases")!)
                Text("NoAdsNoWorries 1.5.0").font(.caption)
            }
        }
    }
}

private struct FeatureCover: View {
    let skin: Skin
    var body: some View {
        let accent = skin.colors[2]
        ZStack(alignment:.leading) {
            LinearGradient(colors:[skin.colors[0].opacity(0.45),skin.colors[1],accent],startPoint:.topLeading,endPoint:.bottomTrailing)
            RadialGradient(colors:[.pink.opacity(0.85),.clear],center:.center,startRadius:2,endRadius:165)
            Canvas { context, size in
                for layer in 0..<3 {
                    var path = Path()
                    path.move(to:CGPoint(x:0,y:size.height))
                    for i in 0...65 {
                        let t = Double(i)/65
                        let v = sin(t*10+Double(layer)) * 0.056 + 0.65 + Double(layer)*0.12
                        path.addLine(to:CGPoint(x:size.width*t,y:size.height*v))
                    }
                    path.addLine(to:CGPoint(x:size.width,y:size.height))
                    path.closeSubpath()
                    context.fill(path,with:.color(.black.opacity(0.24)))
                }
            }
            LinearGradient(colors:[.black.opacity(0.5),.clear],startPoint:.leading,endPoint:.trailing)
            GeometryReader { geo in
                let diameter = min(geo.size.height*1.21,geo.size.width*0.66)
                ZStack {
                    Circle().fill(AngularGradient(colors:[.black,.indigo,.black,.gray,.black,.purple.opacity(0.9),.black],center:.center))
                    ForEach(0..<22,id:\.self) { i in
                        Circle().stroke(.white.opacity(0.11),lineWidth:0.6).padding(CGFloat(i)*diameter*0.014)
                    }
                    Circle().fill(LinearGradient(colors:[.white,accent,skin.colors[0]],startPoint:.topLeading,endPoint:.bottomTrailing)).frame(width:diameter*0.35)
                    Circle().fill(.black).frame(width:diameter*0.065)
                }.frame(width:diameter,height:diameter).shadow(radius:8).position(x:geo.size.width*0.83,y:geo.size.height*0.46)
            }
            VStack(alignment:.leading,spacing:17){
                Label("GỢI Ý HÔM NAY",systemImage:"waveform").font(.caption2.bold()).tracking(1)
                Text("Lofi thư giãn").font(.title2.bold()).lineLimit(1).minimumScaleFactor(0.7)
                Label("Khám phá",systemImage:"arrow.up.right").font(.caption.bold()).padding(.horizontal,14).padding(.vertical,9).background(.thinMaterial,in:Capsule())
            }.padding(18).shadow(radius:4)
        }.frame(height:176).clipShape(RoundedRectangle(cornerRadius:26)).overlay(RoundedRectangle(cornerRadius:26).stroke(.white.opacity(0.36)))
    }
}

private enum Topic: String, CaseIterable {
    case acoustic = "Acoustic", travel = "Du lịch", space = "Vũ trụ", nature = "Thiên nhiên", podcast = "Podcast", focus = "Tập trung"
    var style: (String,Color,Color) {
        switch self {
        case .acoustic: return ("waveform",.pink,.orange)
        case .travel: return ("sun.horizon.fill",.orange,.indigo)
        case .space: return ("moon.stars.fill",.indigo,.purple)
        case .nature: return ("leaf.fill",.teal,.green)
        case .podcast: return ("mic.fill",.purple,.pink)
        case .focus: return ("headphones",.blue,.teal)
        }
    }
}
private struct TopicCard: View {
    let topic: Topic
    var body: some View {
        let (symbol,first,second)=topic.style
        ZStack {
            LinearGradient(colors:[first.opacity(0.68),second.opacity(0.68)],startPoint:.topLeading,endPoint:.bottomTrailing)
            Image(systemName:symbol).font(.system(size:54,weight:.medium)).foregroundStyle(.white.opacity(0.65)).offset(x:22,y:-13)
            LinearGradient(colors:[.clear,.black.opacity(0.72)],startPoint:.top,endPoint:.bottom)
            Text(topic.rawValue).font(.headline).frame(maxWidth:.infinity,maxHeight:.infinity,alignment:.bottomLeading).padding(13)
        }.frame(height:104).clipShape(RoundedRectangle(cornerRadius:21)).overlay(RoundedRectangle(cornerRadius:21).stroke(.white.opacity(0.24)))
    }
}

private struct Disc: View {
    let art: UIImage?
    let accent: Color
    let playing: Bool
    @State private var base = Date()
    @State private var previous = 0.0
    var body: some View {
        TimelineView(.animation(minimumInterval:1.0/30, paused:!playing)) { context in
            ZStack {
                Circle().fill(AngularGradient(colors:[.black,.gray,.black,accent,.black],center:.center))
                ForEach(1..<10,id:\.self) { i in
                    Circle().stroke(Color.white.opacity(0.25),lineWidth:0.6).scaleEffect(0.63+CGFloat(i)*0.036)
                }
                if let art { Image(uiImage:art).resizable().scaledToFill().clipShape(Circle()).scaleEffect(0.58) }
                Circle().fill(.black).frame(width:10,height:10)
            }.aspectRatio(1,contentMode:.fit).rotationEffect(.degrees(previous+(playing ? context.date.timeIntervalSince(base)*25 : 0)))
        }.onChange(of:playing){ value in
            if value { base=Date() } else { previous += Date().timeIntervalSince(base)*25 }
        }
    }
}

private struct FocusControls: View {
    @ObservedObject var model: Studio
    @State private var visible = false
    @State private var timer = 0
    @Environment(\.accessibilityVoiceOverEnabled) private var voiceOver

    var body: some View {
        GeometryReader { geo in
            ZStack {
                Color.clear
                    .contentShape(Rectangle())
                    .onTapGesture { visible.toggle(); timer += 1 }
                    .gesture(DragGesture(minimumDistance: 15).onEnded { value in
                        let start = value.startLocation
                        guard start.y >= 24, start.y < geo.size.height - 20,
                              (0.38...0.62).contains(start.x / max(geo.size.width, 1)) else { return }
                        if FocusSwipe.finish(dx: value.translation.width, dy: value.translation.height,
                                             height: geo.size.height, exiting: true) {
                            model.leaveFocus()
                        }
                    })
                    .accessibilityLabel("Chỉ xem")
                    .accessibilityAction(.escape) { model.leaveFocus() }
                if visible || voiceOver {
                    HStack(spacing: 22) {
                        Button { model.leaveFocus() } label: {
                            Image(systemName:"arrow.down.right.and.arrow.up.left").frame(width:44, height:44)
                        }.accessibilityLabel("Thoát Chỉ xem")
                        Button { model.command("v.currentTime=Math.max(0,v.currentTime-10)"); timer += 1 } label: {
                            Image(systemName:"gobackward.10").frame(width:44,height:44)
                        }.accessibilityLabel("Lùi 10 giây")
                        Button { model.command("if(v.paused){v.play()}else{v.pause()}"); timer += 1 } label: {
                            Image(systemName:model.playing ? "pause.fill":"play.fill").frame(width:44,height:44)
                        }.accessibilityLabel(model.playing ? "Tạm dừng":"Phát")
                        Button { model.command("v.currentTime+=10"); timer += 1 } label: {
                            Image(systemName:"goforward.10").frame(width:44,height:44)
                        }.accessibilityLabel("Tiến 10 giây")
                    }
                    .font(.title2).foregroundStyle(.white)
                    .padding(8).background(.black.opacity(0.65), in: Capsule())
                }
            }
            .task(id: timer) {
                guard visible else { return }
                do { try await Task.sleep(nanoseconds: 3_000_000_000) } catch { return }
                if !Task.isCancelled { visible = false }
            }
        }
    }
}
