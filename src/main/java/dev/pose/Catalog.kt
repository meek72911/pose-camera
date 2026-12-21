package dev.pose

import kotlin.math.*

data class Pt(val x:Float,val y:Float) {
    fun move(dx:Int,dy:Int)=Pt(x+dx,y+dy)
    fun rotate(deg:Int,around:Pt):Pt {
        val r=Math.toRadians(deg.toDouble())
        val u=x-around.x
        val v=y-around.y
        return Pt(around.x+(u*cos(r)-v*sin(r)).toFloat(),around.y+(u*sin(r)+v*cos(r)).toFloat())
    }
}
data class Limb(val ex:Int,val ey:Int,val wx:Int,val wy:Int) {
    fun rev()=Limb(-ex,ey,-wx,wy)
}
data class Legs(val a:Limb,val b:Limb=a.rev())
data class Figure(val head:Pt,val chin:Int,val neck:Pt,val hip:Pt,
                  val arms:List<List<Pt>>,val legs:List<List<Pt>>) {
    val points=listOf(head,neck,hip)+arms.flatten()+legs.flatten()
}
data class Pose(val name:String,val cue:String,val group:String,val style:String,val edit:String,val figures:List<Figure>,
                val collection:String="Original",val stance:String="",val photographer:String="") {
    val points=figures.flatMap { it.points }
    val left=points.minOf { it.x }-13
    val right=points.maxOf { it.x }+13
    val top=min(points.minOf { it.y }-8,figures.minOf { it.head.y }-18)
    val bottom=points.maxOf { it.y }+10
    fun matches(filter:String)=when(filter){
        "All"->true
        "New"->collection!="Original"
        "Men first"->collection!="Original" && edit=="m"
        "Open"->collection!="Original" && edit=="mw"
        "Solo"->figures.size==1
        "Men"->edit.contains('m')
        "Women"->edit.contains('w')
        else->filter==group || filter==style || filter==collection
    }
}
object Catalog {
    val filters by lazy { listOf("All","New","Men first","Open")+Studio.categories+listOf("Original","Standing","Sitting","Portrait","Couples","Casual","Bold","Soft","Solo","Men","Women") }
    val rest=Limb(-4,29,-2,57)
    val hip=Limb(-19,22,3,40)
    val hair=Limb(-26,4,3,-16)
    val crown=Limb(-22,-18,4,-38)
    val high=Limb(-12,-27,-16,-55)
    val reach=Limb(-23,-18,-46,-34)
    val wing=Limb(-29,0,-57,1)
    val low=Limb(-20,22,-42,40)
    val wave=Limb(-26,12,-33,-16)
    val box=Limb(-29,0,-30,-28)
    val curl=Limb(-16,24,-8,-2)
    val pocket=Limb(-10,28,8,49)
    val fold=Limb(0,28,27,19)
    val cross=Limb(6,28,30,9)
    val wrist=Limb(-1,29,21,47)
    val chin=Limb(7,28,18,1)
    val cheek=Limb(-9,23,8,-1)
    val collar=Limb(-10,24,14,9)
    val brow=Limb(-20,-20,8,-25)
    val arch=Limb(-10,-27,16,-43)
    val offer=Limb(-4,28,-31,21)
    val down=Limb(-29,1,-31,29)
    val back=Limb(-14,25,10,37)
    val point=Limb(-28,7,-54,-4)
    val lap=Limb(-4,29,13,51)
    val heart=Limb(-9,23,18,12)
    val tall=Legs(Limb(-2,44,-3,87))
    val wide=Legs(Limb(-16,41,-32,81))
    val step=Legs(Limb(0,44,-3,87),Limb(16,40,30,82))
    val toe=Legs(Limb(0,44,-2,87),Limb(20,37,5,77))
    val narrow=Legs(Limb(6,44,9,87),Limb(-5,44,1,87))
    val walk=Legs(Limb(-18,40,-28,82),Limb(7,43,34,76))
    val ankles=Legs(Limb(13,42,30,82),Limb(-3,44,-8,86))
    val kick=Legs(Limb(0,44,0,87),Limb(11,42,49,23))
    val skater=Legs(Limb(-25,36,-12,77),Limb(27,34,59,63))
    val tree=Legs(Limb(1,44,0,87),Limb(30,29,-5,46))
    val bent=Legs(Limb(-30,32,-28,75))
    val side=Legs(Limb(-39,14,-44,57),Limb(-30,14,-22,57))
    val chair=Legs(Limb(-10,18,-13,60))
    val perch=Legs(Limb(-16,12,-10,55),Limb(12,19,39,53))
    val open=Legs(Limb(-26,14,-28,56))
    val tucked=Legs(Limb(-36,16,5,32),Limb(-19,23,22,34))
    val floor=Legs(Limb(-41,10,-6,31),Limb(40,9,1,34))
    val knee=Legs(Limb(-23,-28,-31,14),Limb(40,0,8,17))
    val stretch=Legs(Limb(-23,-29,-37,11),Limb(43,4,85,13))
    val long=Legs(Limb(-43,6,-85,14),Limb(-35,14,-76,23))
    val crossed=Legs(Limb(16,16,36,53),Limb(-3,18,-12,59))
    internal fun figure(a:Limb,b:Limb,l:Legs?,lean:Int,tilt:Int,x:Int=0,y:Int=0):Figure {
        val h=Pt(x.toFloat(),y.toFloat())
        fun chain(base:Pt,v:Limb,rot:Int)=listOf(base,base.move(v.ex,v.ey),base.move(v.wx,v.wy)).map { it.rotate(rot,h) }
        val neck=h.move(0,-52)
        return Figure(neck.move(0,-23).rotate(tilt,neck).rotate(lean,h),tilt+lean,neck.rotate(lean,h),h,
            listOf(chain(neck.move(-18,0),a,lean),chain(neck.move(18,0),b.rev(),lean)),
            if(l==null) emptyList() else listOf(chain(h.move(-10,0),l.a,0),chain(h.move(10,0),l.b,0)))
    }
    private val original=buildList<Pose> {
        fun pose(name:String,cue:String,a:Limb,b:Limb,l:Legs?=null,r:Int=0,t:Int=0,
                 style:String="Casual",edit:String="mw",sit:Boolean=false) {
            add(Pose(name,cue,if(l==null)"Portrait" else if(sit)"Sitting" else "Standing",
                style,edit,listOf(figure(a,b,l,r,t))))
        }
        val bold="Bold"; val soft="Soft"; val m="m"; val w="w"
        pose("Easy angle","Rest one hand at your waist. Slide the other foot out.",hip,rest,step,-4,8,soft)
        pose("Open sky","Stretch both arms into a V. Keep your feet wide.",reach,reach,wide,0,-6,bold)
        pose("Street stride","Step forward and swing the opposite arm across.",low,fold,walk,7,-5)
        pose("Crown tilt","Touch the top of your head. Cross your ankles.",crown,pocket,ankles,5,-13,soft,w)
        pose("In balance","Float one foot to your calf. Meet your hands overhead.",arch,arch,tree,-5,3,soft)
        pose("First wave","Lift one heel behind you. Wave on that side.",rest,wave,kick,-6,8)
        pose("Lookout","Shade your eyes. Plant the opposite hand on your hip.",brow,hip,wide,6,0,bold,m)
        pose("Runway","Cross one foot in front. Let both arms hang.",rest,rest,ankles,4,-6,soft)
        pose("Power frame","Raise bent arms to shoulder level. Soften both knees.",box,box,bent,0,0,bold)
        pose("Windmill","Lean sideways with one arm up and one arm low.",reach,low,wide,12,-6,bold)
        pose("Daydream","Touch your cheek. Turn one knee outward.",cheek,rest,toe,-4,-10,soft,w)
        pose("Wall break","Fold your arms. Rest one toe beside the other foot.",fold,cross,toe,8,-8,"Casual",m)
        pose("Airplane","Spread both arms and bend one leg behind you.",wing,wing,kick,-13,8,bold)
        pose("Side stretch","Reach overhead and tip away from the lifted arm.",high,hip,wide,19,-4)
        pose("Double denim","Hook both thumbs in pockets. Step one foot out.",pocket,pocket,step,-6,-5,"Casual",m)
        pose("Half halo","Curve one arm overhead. Float the other out.",arch,wing,narrow,-8,10,soft,w)
        pose("High five","Reach straight up with one hand. Keep the other low.",rest,high,tall,2,7)
        pose("Hands behind","Bring both hands behind your waist. Tilt your head.",back,back,narrow,2,14,soft)
        pose("Side lunge","Bend one knee. Reach in the same direction.",point,hip,skater,-12,3,bold,m)
        pose("Soft wings","Lift both arms slightly. Bring your knees close.",low,low,narrow,0,-9,soft)
        pose("Hair sweep","Reach into your hair. Take a long step.",hair,low,walk,-5,-8)
        pose("Sleeve check","Hold the opposite wrist low. Keep your feet apart.",wrist,lap,wide,-3,-7)
        pose("Goal line","Reach both arms up and bend your knees.",high,high,bent,0,3,bold)
        pose("Going places","Point sideways. Step toward your pointing hand.",pocket,point,step,6,-3)
        pose("Collar pop","Lift both hands to your collar. Stand tall.",collar,collar,tall,3,-7,"Casual",m)
        pose("Kite","Lift a bent knee. Use both arms for balance.",wing,reach,tree,-6,5,bold)
        pose("Full sail","Set both hands on hips. Take a wide stance.",hip,hip,wide,0,7,bold)
        pose("Dance break","Bend one arm up and the other down. Lean sideways.",box,down,step,11,-9,bold)
        pose("Warm layers","Hold one shoulder and let the other arm fall.",cross,rest,narrow,-5,10,soft)
        pose("Sun catcher","Turn one palm up. Reach the opposite arm high.",offer,reach,wide,-6,0)
        pose("Backstage","Bring both hands behind your head. Point one toe.",hair,hair,toe,6,-8,"Casual",w)
        pose("On the move","Bend both elbows and kick one heel back.",curl,offer,kick,-10,4,bold)
        pose("Heart step","Bring fingertips together at your chest. Cross your feet.",heart,heart,ankles,3,9,soft)
        pose("Long line","Reach straight to the side. Rest one hand at your neck.",wing,collar,wide,-4,2)
        pose("Low glide","Shift over one knee. Float both hands low.",low,low,skater,-16,4,bold)
        pose("Headphones","Cup both ears and lean over one leg.",cheek,cheek,step,-10,6)
        fun seat(n:String,c:String,a:Limb,b:Limb,l:Legs,r:Int=0,t:Int=0,s:String="Casual",e:String="mw") =
            pose(n,c,a,b,l,r,t,s,e,true)
        val brace=Limb(-14,26,-25,52)
        val kneeRest=Limb(-13,25,-19,51)
        val hug=Limb(-17,21,8,30)
        seat("Cafe corner","Angle your knees together. Support your chin.",chin,lap,side,-6,4,soft)
        seat("Front row","Sit tall with hands on your knees.",kneeRest,kneeRest,open)
        seat("Library steps","Cross your legs. Fold your arms loosely.",fold,cross,crossed,5,3,"Casual",m)
        seat("Picnic","Sit cross-legged. Place a palm beside you.",brace,lap,floor,-8,10,soft)
        seat("Bench end","Stretch one foot out. Lean onto the other hand.",brace,hip,perch,-10,0)
        seat("Lakeside","Stretch both legs sideways. Lean back on your palm.",lap,brace,long,16,-6)
        seat("Side saddle","Tuck your feet behind you. Brush your hair back.",hair,brace,tucked,8,-8,soft,w)
        seat("Quiet corner","Pull one knee up. Wrap both arms around it.",hug,fold,knee,-8,5,soft)
        seat("Morning stretch","Sit cross-legged and reach for the sky.",high,high,floor)
        seat("Window seat","Cross your legs. Rest one elbow high to the side.",wing,lap,crossed,-6,9)
        seat("Low perch","Lean forward slightly. Bring your hands together.",wrist,wrist,open,2,0,bold,m)
        seat("Coach","Sit wide with hands behind your head.",hair,hair,open,0,-6,bold)
        seat("Small hello","Keep your knees close. Wave beside your face.",wave,lap,chair,5,-8)
        seat("Sun lounge","Bend one knee. Shield your eyes with a hand.",brow,brace,stretch,9,-5)
        seat("Still water","Sit tall. Touch fingertips together overhead.",arch,arch,chair,0,0,soft,w)
        seat("Near and far","Rest one arm on a knee. Extend the other sideways.",hug,wing,stretch,-5,8)
        seat("Floor fan","Sit with legs folded to one side. Reach out and up.",reach,low,tucked,7,-6,bold,w)
        seat("Listening","Prop up your cheek. Rest the other hand on your knee.",cheek,kneeRest,perch,-9,-6)
        seat("Shoulder line","Angle the knees. Touch the opposite shoulder.",cross,brace,side,9,-10)
        seat("Gathered","Cross your ankles under the seat. Hold both elbows.",fold,fold,Legs(Limb(-9,18,21,52)),0,5,soft)
        seat("Roof deck","Sit cross-legged and lean under one raised arm.",arch,brace,floor,16,-4,soft)
        seat("Platform","Straighten your legs. Twist and point back.",lap,point,long,4,6,bold,m)
        seat("Easy chair","Lean back. Stretch both arms along the seat back.",wing,wing,perch,-4,6)
        seat("Park steps","Sit with one knee up. Bend your arm beside your head.",curl,brace,knee,-6,-6)
        seat("Curtain call","Cross your legs. Lift one arm straight up.",high,kneeRest,crossed,6,0,bold)
        seat("Book club","Rest one hand at your collar and one on your lap.",collar,lap,chair,-5,5,soft)
        pose("Chin shelf","Rest your chin on one hand. Support the elbow.",Limb(13,22,18,-4),fold,null,0,6,soft)
        pose("Soft frame","Bring both hands below your cheeks.",cheek,cheek,null,0,-5,soft,w)
        pose("Brim light","Lift one hand above your eyes. Stand square.",brow,rest)
        pose("Folded arms","Fold one forearm above the other.",fold,cross,null,0,0,bold,m)
        pose("On the line","Rest one hand at your ear. Relax the other shoulder.",hair,rest,null,-5,9)
        pose("Two palms","Turn both palms up near waist height.",offer,offer)
        pose("Neckline","Touch one collarbone. Let the other arm fall.",collar,rest,null,3,-7,soft)
        pose("Picture frame","Set one forearm above your head and one below.",crown,fold,null,-4,7,bold)
        pose("Head tilt","Drop your shoulders. Tilt your head to one side.",rest,rest,null,0,16,soft)
        pose("Reach through","Stretch one arm out. Bring the other hand to your face.",wing,cheek,null,4,4)
        pose("High arch","Touch fingertips above your head.",arch,arch,null,0,-4,soft)
        pose("Sharp turn","Bend one elbow upward. Point away with the other arm.",box,point,null,4,-7,bold,m)
        pose("Warm hug","Hold your upper arms. Tilt toward the top hand.",Limb(11,22,35,1),Limb(11,22,35,1),null,-2,10,soft)
        pose("Tiny heart","Make a heart with both hands just below your neck.",heart,heart)
        pose("Sidelight","Lift one elbow. Let the opposite wrist hang.",hair,down,null,4,-6,bold,w)
        pose("Double take","Bend both elbows up and turn your palms forward.",wave,wave)
        pose("Jacket lapels","Grip both sides of your jacket. Relax your jaw.",Limb(2,28,7,4),Limb(2,28,7,4),null,-3,4,"Casual",m)
        pose("Long neck","Lift one arm overhead. Touch the opposite shoulder.",high,cross,null,5,-9,bold)
        pose("Round window","Curve one hand above and one below your face.",arch,chin,null,0,-7,soft,w)
        pose("Light push","Extend both arms diagonally away from you.",reach,low,null,-4,4,bold)
        pose("Chin cradle","Meet both hands below your chin. Keep elbows in.",chin,chin,null,0,3,soft)
        pose("Back of mind","Spread your elbows and rest hands behind your head.",hair,hair)
        pose("Near the wall","Lean toward one raised forearm. Relax the other arm.",box,rest,null,-10,7)
        pose("Presenter","Lift an open palm. Gesture toward it across your chest.",offer,fold,null,-3,4)
        pose("Curtains","Lift both elbows and let your forearms hang down.",down,down,null,0,-7,bold)
        pose("Sunrise","Reach wide to both sides. Keep shoulders low.",wing,wing,null,0,0,bold)
        pose("Over here","Raise one bent arm. Place the other hand at your waist.",wave,hip,null,4,5)
        pose("Side sweep","Reach across your chest toward an extended arm.",cross,wing,null,6,-4,bold,m)
        pose("Loose cuffs","Bring one wrist across your waist. Touch the other sleeve.",wrist,lap)
        pose("Updraft","Lift one arm high and extend the other sideways.",high,wing,null,-5,8)
        pose("Flower","Spread fingertips outward beneath your jaw.",Limb(-18,14,6,-2),Limb(-18,14,6,-2),null,3,6,soft,w)
        pose("Eyes up","Put both hands at your hairline. Keep your elbows wide.",brow,brow)
        fun duo(n:String,c:String,a:Limb,b:Limb,d:Limb,e:Limb,l:Legs?,k:Legs?,space:Int,
                ra:Int=0,rb:Int=0,style:String="Casual") {
            add(Pose(n,c,"Couples",style,"mw",listOf(
                figure(a,b,l,ra,6,-space,if(l==chair && k==tall)27 else 0),figure(d,e,k,rb,-6,space))))
        }
        val join=Limb(-13,26,-23,53)
        val five=Limb(-23,-17,-32,-44)
        duo("Linked","Hold hands low between you. Let outside arms hang.",rest,join,join,rest,tall,tall,41)
        duo("High five together","Meet palms above the space between you.",hip,five,five,hip,step,tall,50,0,0,bold)
        duo("Shoulder to shoulder","Stand close. Tip your heads together.",pocket,rest,rest,pocket,null,null,24,5,-5,soft)
        duo("Twin wings","Stretch outside arms wide. Rest inner hands on hips.",wing,hip,hip,wing,wide,wide,45)
        duo("Shared seat","Sit side by side. Lean toward each other.",brace,lap,lap,brace,chair,chair,35,7,-7,soft)
        duo("Side by side","Fold your arms. Lean slightly apart.",fold,cross,cross,fold,null,null,24,-9,9,bold)
        duo("Off we go","Take a step together. Swing opposite arms.",low,fold,rest,low,walk,walk,46,5,5)
        duo("Two waves","Wave with outside hands. Turn slightly inward.",wave,pocket,lap,wave,null,null,31,4,-4)
        duo("Double crown","Sit cross-legged. Raise the outside arms.",high,lap,lap,high,floor,floor,55,6,-6)
        duo("Star pair","Reach up and out. Join inside hands low.",reach,join,join,reach,wide,wide,41,0,0,bold)
        duo("Double portrait","Rest chins on outside hands. Keep inner elbows low.",chin,fold,fold,chin,null,null,26,4,-4,soft)
        duo("Bridge","Stretch inside arms straight across to meet.",hip,wing,wing,hip,tall,tall,75)
        duo("Mixed levels","Sit on one side. Stand next to the seat and wave.",lap,lap,rest,wave,chair,tall,38)
        duo("Secret","Cup a hand beside your mouth. Partner leans in.",rest,cheek,rest,hair,null,null,31,8,-8,soft)
        duo("Two directions","Point away from each other. Keep inside arms folded.",point,fold,fold,point,null,null,29,-4,4,bold)
        duo("Festival","Lift both outside arms. Meet inside palms overhead.",reach,five,five,reach,null,null,50)
    }
    val all by lazy { original+Studio.all }
}
