package dev.pose

import org.junit.Test
import org.junit.Assert.*
import kotlin.math.*

class CatalogTest {
    @Test fun content(){
        val poses=Catalog.all
        assertEquals(310,poses.size)
        assertEquals(poses.size,poses.distinctBy {it.name}.size)
        assertEquals(poses.size,poses.distinctBy {it.cue}.size)
        assertEquals(mapOf("Standing" to 36,"Sitting" to 26,"Portrait" to 32,"Couples" to 16),
            poses.take(110).groupingBy{it.group}.eachCount())
        for(f in Catalog.filters)assertTrue(f,poses.any {it.matches(f)})
        for(p in poses){
            assertTrue(p.name,p.matches("All") && p.matches(p.group) && p.matches(p.style))
            assertTrue(p.cue,p.cue.split(" ").size in 3..25)
            assertEquals(if(p.group=="Couples")2 else 1,p.figures.size)
        }
    }
    @Test fun additions(){
        val all=Catalog.all
        val added=all.drop(110)
        assertEquals(200,added.size)
        assertTrue(all.take(110).all{it.collection=="Original"})
        assertEquals(140,all.count{it.matches("Men first")})
        assertEquals(60,all.count{it.matches("Open")})
        assertEquals(200,added.distinctBy {it.photographer}.size)
        assertTrue(added.all{it.photographer.length>24 && it.stance.contains("chin",true)})
        assertEquals(listOf(30,26,26,24,22,20,18,16,10,8),Studio.categories.map { key->added.count{it.collection==key} })
        assertEquals(8,added.count{it.figures.size==2})
        assertTrue(added.filter{it.figures.size==2}.all{it.matches("Open")})
    }
    @Test fun geometry(){
        for(p in Catalog.all){
            assertTrue(p.name,p.points.all {it.x in p.left..p.right && it.y in p.top..p.bottom})
            for(f in p.figures){
                assertEquals(2,f.arms.size)
                assertTrue(f.legs.size==2 || f.legs.isEmpty())
                for(l in f.arms+f.legs){
                    assertEquals(3,l.size)
                    l.zipWithNext().forEach { (a,b) ->
                        val d=hypot(a.x-b.x,a.y-b.y)
                        assertTrue("${p.name} limb length $d",d in 14f..47f)
                    }
                }
                assertEquals(52f,hypot(f.neck.x-f.hip.x,f.neck.y-f.hip.y),.001f)
                assertEquals(23f,hypot(f.head.x-f.neck.x,f.head.y-f.neck.y),.001f)
            }
        }
    }
    @Test fun distinctEvenAfterReflection(){
        fun signature(p:Pose,flip:Boolean):List<Pt>{
            fun <T> order(l:List<T>)=if(flip)l.reversed() else l
            return order(p.figures).flatMap {f->
                listOf(f.head,f.neck,f.hip)+order(f.arms).flatten()+order(f.legs).flatten()
            }.map {Pt(if(flip)-it.x else it.x,it.y)}
        }
        val poses=Catalog.all
        for(i in poses.indices)for(j in 0 until i){
            val a=signature(poses[i],false)
            for(reflect in listOf(false,true)){
                val b=signature(poses[j],reflect)
                if(a.size==b.size){
                    val rms=sqrt(a.zip(b).sumOf{(u,v)->((u.x-v.x).pow(2)+(u.y-v.y).pow(2)).toDouble()}/a.size)
                    assertTrue("${poses[i].name} vs ${poses[j].name} ($rms)",rms>(if(i>=110)5.0 else 4.0))
                }
            }
        }
    }
}
