package dev.pose

import android.content.Context
import android.graphics.*
import android.view.*
import kotlin.math.*

val mint=Color.rgb(180,255,205)
val ink=Color.rgb(13,19,21)
val panel=Color.rgb(31,40,43)
val muted=Color.rgb(185,198,200)

class Guide(context:Context,var pose:Pose,val card:Boolean=false):View(context) {
    var flip=false
    var visible=true
    var grid=false
    var opacity=.9f
    var size=1f
    var dx=0f
    var dy=0f
    var tap:((Float,Float)->Unit)?=null
    var resized:(()->Unit)?=null
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap=Paint.Cap.ROUND
        strokeJoin=Paint.Join.ROUND
    }
    private val density=resources.displayMetrics.density
    private val path=Path()
    private var startX=0f
    private var startY=0f
    private var oldX=0f
    private var oldY=0f
    private var moved=false
    private val pinch=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(detector:ScaleGestureDetector):Boolean{
            size=(size*detector.scaleFactor).coerceIn(.4f,1.8f)
            resized?.invoke()
            invalidate()
            return true
        }
    })
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(card)return false
        if(visible)pinch.onTouchEvent(e)
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN -> {
                startX=e.x; startY=e.y; oldX=dx; oldY=dy; moved=false
            }
            MotionEvent.ACTION_POINTER_DOWN -> moved=true
            MotionEvent.ACTION_POINTER_UP -> {
                val i=if(e.actionIndex==0)1 else 0
                startX=e.getX(i); startY=e.getY(i); oldX=dx; oldY=dy
            }
            MotionEvent.ACTION_MOVE -> {
                val x=e.x-startX; val y=e.y-startY
                if(hypot(x,y)>density*6)moved=true
                if(visible && moved && e.pointerCount==1){
                    dx=(oldX+x/width).coerceIn(-.43f,.43f)
                    dy=(oldY+y/height).coerceIn(-.43f,.43f)
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> if(!moved)tap?.invoke(e.x,e.y)
        }
        return true
    }
    fun reset(){
        size=1f; dx=0f; dy=0f; opacity=.9f; flip=false; visible=true
        invalidate()
    }
    override fun onDraw(c:Canvas){
        val w=width.toFloat(); val h=height.toFloat()
        if(grid){
            paint.style=Paint.Style.STROKE
            paint.strokeWidth=density*.7f
            paint.color=0x99ffffff.toInt()
            for(i in 1..2){
                c.drawLine(i*w/3,0f,i*w/3,h,paint)
                c.drawLine(0f,i*h/3,w,i*h/3,paint)
            }
        }
        if(!visible)return
        val q=pose
        val scale=min(w/(q.right-q.left),h/(q.bottom-q.top))*size*if(card) .85f else .89f
        val line=if(card)max(.8f*density/scale,1.45f) else (density*1.65f/scale).coerceIn(.7f,3f)
        c.saveLayerAlpha(0f,0f,w,h,if(card)255 else (255*opacity).toInt())
        c.translate(w*(.5f+dx),h*(.5f+dy))
        c.scale(if(flip)-scale else scale,scale)
        c.translate(-(q.left+q.right)/2,-(q.top+q.bottom)/2)
        q.figures.forEachIndexed { i,f ->
            val color=if(i==0)mint else Color.rgb(255,211,156)
            fun stroke(points:List<Pt>,width:Float){
                paint.style=Paint.Style.STROKE
                paint.strokeWidth=width
                path.rewind()
                path.moveTo(points[0].x,points[0].y)
                for(j in 1 until points.size)path.lineTo(points[j].x,points[j].y)
                c.drawPath(path,paint)
            }
            fun shape(extra:Float){
                stroke(listOf(f.head,f.neck),9f+extra)
                paint.style=Paint.Style.FILL
                c.save()
                c.translate(f.head.x,f.head.y)
                c.rotate(f.chin.toFloat())
                c.drawOval(-11-extra/2,-15-extra/2,11+extra/2,15+extra/2,paint)
                c.restore()
                val a=f.arms[0][0]; val b=f.arms[1][0]
                path.rewind()
                path.moveTo(a.x,a.y)
                path.lineTo(b.x,b.y)
                path.lineTo(f.hip.x+10,f.hip.y)
                path.lineTo(f.hip.x-10,f.hip.y)
                path.close()
                paint.style=Paint.Style.FILL_AND_STROKE
                paint.strokeWidth=10+extra
                c.drawPath(path,paint)
                for(l in f.legs){
                    stroke(l,12f+extra)
                    stroke(l.take(2),15f+extra)
                    val end=l.last()
                    stroke(listOf(end,end.move(if(end.x<f.hip.x)-8 else 8,3)),8f+extra)
                }
                for(l in f.arms)stroke(l,9f+extra)
            }
            if(card){
                paint.color=color
                shape(0f)
                paint.color=panel
                for(l in f.arms)stroke(l,line*1.1f)
            }else{
                paint.color=ink
                shape(line*3.6f)
                paint.color=color
                shape(line*2.1f)
                paint.blendMode=BlendMode.CLEAR
                shape(0f)
                paint.blendMode=null
                for(l in f.arms){
                    paint.color=ink; stroke(l,line*1.65f)
                    paint.color=color; stroke(l,line*.8f)
                }
            }
        }
        c.restore()
    }
}
