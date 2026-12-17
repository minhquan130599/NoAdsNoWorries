import Foundation
#if canImport(CoreGraphics)
import CoreGraphics
#endif
let clip = Video.parse("https://youtu.be/abcdefghijk?t=8")!
precondition(Video.parse("https://m.youtube.com/watch?v=abcdefghijk")==clip)
precondition(Video.parse("https://youtube.com/shorts/abcdefghijk")==clip)
precondition(Video.parse("https://youtube.com.invalid/watch?v=abcdefghijk")==nil)
precondition(Video.parse("https://youtube.com/watch?v=invalid")==nil)
var shelf = Shelf()
shelf.toggle(clip)
shelf.toggle(clip,inList:"Lofi")
shelf.log(clip)
shelf.log(clip)
precondition(shelf.recent.count==1)
let data = try JSONEncoder().encode(shelf)
let copy = try JSONDecoder().decode(Shelf.self,from:data)
precondition(copy.saved == [clip] && copy.lists["Lofi"] == [clip])
shelf.toggle(clip)
precondition(shelf.saved.isEmpty)
for i in 0...66 { shelf.log(Video(id:String(i),title:"test")) }
precondition(shelf.recent.count==60)
print("Library checks passed")
var recommendations = Shelf()
recommendations.log(Video(id:"abcdefghijk",title:"Piano buổi sáng"))
let next = Video(id:"xyz12345678",title:"Piano thư giãn")
recommendations.saved = [next, Video(id:"another1234",title:"Biển"), recommendations.recent[0]]
recommendations.lists = ["Nhạc":[next]]
precondition(recommendations.picks(privateMode:false) == [next])
precondition(recommendations.picks(privateMode:true).isEmpty)

let area = CGRect(x: 20, y: 40, width: 320, height: 180)
func starts(_ x: CGFloat, _ y: CGFloat, _ vx: CGFloat = 0) -> Bool {
    FocusSwipe.accepts(start: CGPoint(x: x, y: y), in: area, velocity: CGPoint(x: vx, y: 120))
}
precondition(starts(180, 95))
precondition(!starts(50, 95) && !starts(300, 95))
precondition(!starts(180, 190) && !starts(180, 34) && !starts(180, 270))
precondition(!starts(180, 110, 110))
precondition(!FocusSwipe.finish(dx: 0, dy: 30, height: 180, exiting: false))
precondition(FocusSwipe.finish(dx: 0, dy: 55, height: 180, exiting: false))
precondition(!FocusSwipe.finish(dx: 0, dy: 55, height: 180, exiting: true))
precondition(FocusSwipe.finish(dx: 0, dy: -90, height: 800, exiting: true))
print("Focus swipe checks passed")
