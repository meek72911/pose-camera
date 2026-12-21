package dev.pose

import android.Manifest
import android.app.Dialog
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.ImageDecoder
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.*
import android.util.Log
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.google.common.util.concurrent.ListenableFuture
import kotlin.math.*

class MainActivity:ComponentActivity(){
    private val prefs by lazy { getSharedPreferences("settings",MODE_PRIVATE) }
    private val poses=Catalog.all
    private var index=0
    private lateinit var root:LinearLayout
    private lateinit var controls:LinearLayout
    private lateinit var stage:FrameLayout
    private lateinit var preview:PreviewView
    private lateinit var guide:Guide
    private lateinit var label:TextView
    private lateinit var cue:TextView
    private lateinit var info:TextView
    private lateinit var count:TextView
    private lateinit var timer:TextView
    private lateinit var flash:TextView
    private lateinit var grid:TextView
    private lateinit var toggle:TextView
    private lateinit var shutter:TextView
    private lateinit var swap:TextView
    private lateinit var recent:TextView
    private lateinit var lens:TextView
    private lateinit var focus:View
    private var provider:ProcessCameraProvider?=null
    private var camera:Camera?=null
    private var capture:ImageCapture?=null
    private var front=false
    private var delay=0
    private var ticking:CountDownTimer?=null
    private var busy=false
    private var live=false
    private var last:Uri?=null
    private var requested=false
    private var filter="All"
    private var position=0
    private val match=ViewGroup.LayoutParams.MATCH_PARENT
    private val wrap=ViewGroup.LayoutParams.WRAP_CONTENT
    private val landscape get()=resources.configuration.orientation==2
    private val permission=registerForActivityResult(ActivityResultContracts.RequestPermission()){
        if(it)start() else denied()
    }
    private fun dp(i:Int)=(resources.displayMetrics.density*i).roundToInt()
    private fun shape(fill:Int,radius:Int=16,edge:Int=0)=GradientDrawable().apply {
        setColor(fill)
        cornerRadius=dp(radius).toFloat()
        if(edge!=0)setStroke(dp(2),edge)
    }
    private fun words(s:String,sp:Int=14,color:Int=Color.WHITE,bold:Boolean=false)=TextView(this).apply{
        text=s; textSize=sp.toFloat(); setTextColor(color)
        gravity=Gravity.CENTER
        if(bold)typeface=Typeface.DEFAULT_BOLD
        includeFontPadding=false
    }
    private fun action(s:String,click:()->Unit)=words(s,13,Color.WHITE,true).apply {
        background=shape(panel,18)
        isFocusable=true
        setOnClickListener { click() }
    }
    private fun row()=LinearLayout(this).apply { gravity=Gravity.CENTER }
    private fun column()=row().apply { orientation=LinearLayout.VERTICAL }
    private fun LinearLayout.part(v:View,height:Int=44,weight:Float=1f){
        addView(v,LinearLayout.LayoutParams(0,dp(height),weight).apply {setMargins(dp(3),dp(2),dp(3),dp(2))})
    }
    private fun active(v:TextView,on:Boolean){
        v.background=shape(if(on)mint else panel,18)
        v.setTextColor(if(on)ink else Color.WHITE)
    }
    private fun enabled(v:TextView,on:Boolean){
        v.isEnabled=on; v.alpha=if(on)1f else .42f
    }
    private fun message(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        index=prefs.getInt("index",0).coerceIn(poses.indices)
        requested=prefs.getBoolean("asked",false)
        front=state?.getBoolean("front")?:false
        delay=state?.getInt("delay")?:0
        last=(state?.getString("last")?:prefs.getString("last",null))?.let(Uri::parse)
        filter=state?.getString("filter")?:"All"
        root=if(landscape)row() else column()
        root.setBackgroundColor(ink)
        if(Build.VERSION.SDK_INT>=30){
            window.setDecorFitsSystemWindows(false)
            root.setOnApplyWindowInsetsListener { v,i ->
                val a=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(a.left,a.top,a.right,a.bottom)
                i
            }
        }
        stage=FrameLayout(this)
        preview=PreviewView(this).apply {
            implementationMode=PreviewView.ImplementationMode.COMPATIBLE
            scaleType=PreviewView.ScaleType.FILL_CENTER
        }
        stage.addView(preview,match,match)
        guide=Guide(this,poses[index]).apply {
            tap=::meter
            if(state!=null){
                grid=state.getBoolean("grid")
                visible=state.getBoolean("visible",true)
                flip=state.getBoolean("flip")
                size=state.getFloat("size",1f)
                opacity=state.getFloat("opacity",.9f)
                dx=state.getFloat("dx"); dy=state.getFloat("dy")
            }
        }
        stage.addView(guide,match,match)
        focus=View(this).apply {background=shape(0,20,mint); visibility=View.GONE}
        stage.addView(focus,dp(40),dp(40))
        count=words("",68,mint,true).apply {setShadowLayer(8f,0f,2f,ink)}
        stage.addView(count,FrameLayout.LayoutParams(wrap,wrap,Gravity.CENTER))
        info=action("Opening camera…"){if(granted()){ if(camera==null)start() else bind() } else ask()}.apply {
            setPadding(dp(18),dp(14),dp(18),dp(14))
        }
        stage.addView(info,FrameLayout.LayoutParams(wrap,wrap,Gravity.CENTER))
        controls=column().apply {setPadding(dp(7),0,dp(7),dp(4))}
        val top=row().apply {
            grid=action("Grid"){guide.grid=!guide.grid; refresh()}
            timer=action("Timer"){delay=when(delay){0->3;3->10;else->0}; refresh()}
            flash=action("Flash"){
                capture?.let {
                    it.flashMode=if(it.flashMode==ImageCapture.FLASH_MODE_OFF)ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                    refresh()
                }
            }
            lens=action("Lens"){adjustments(false)}
            part(grid);part(timer);part(flash);part(lens)
        }
        flash.visibility=View.GONE; lens.visibility=View.GONE
        if(landscape){
            root.addView(stage,LinearLayout.LayoutParams(0,match,1f))
            controls.addView(top,match,wrap)
        }else{
            top.setPadding(dp(7),dp(3),dp(7),dp(3))
            root.addView(top,match,wrap)
            root.addView(stage,LinearLayout.LayoutParams(match,0,1f))
        }
        label=words("",17,mint,true)
        cue=words("",13,muted).apply {maxLines=4}
        val title=column().apply {
            addView(label,match,dp(26))
            addView(row().apply {
                part(cue,62,4.3f)
                part(action("Tips"){tips()},42,1f)
            },match,wrap)
            setOnClickListener {browse()}
            setPadding(0,dp(4),0,dp(6))
        }
        controls.addView(title,match,wrap)
        controls.addView(row().apply {
            toggle=action("Guide"){guide.visible=!guide.visible;refresh()}
            part(toggle)
            part(action("Flip"){guide.flip=!guide.flip;guide.visible=true;refresh()})
            part(action("Adjust"){guide.visible=true;refresh();adjustments(true)})
            part(action("Next"){val ids=poses.indices.filter {poses[it].matches(filter)}; select(ids[(ids.indexOf(index)+1)%ids.size])})
        },match,wrap)
        val bottom=row()
        bottom.part(action("Poses"){browse()})
        shutter=action(""){shoot()}.apply {contentDescription="Take photo"}
        bottom.addView(shutter,LinearLayout.LayoutParams(dp(68),dp(68)).apply {setMargins(dp(10),dp(5),dp(10),dp(5))})
        swap=action("Swap"){front=!front;bind()}
        recent=action("Photo"){review()}
        bottom.part(swap); bottom.part(recent)
        controls.addView(bottom,match,wrap)
        if(landscape)root.addView(ScrollView(this).apply {addView(controls)},dp(284),match)
        else root.addView(controls,match,wrap)
        setContentView(root)
        preview.previewStreamState.observe(this){
            live=it==PreviewView.StreamState.STREAMING
            if(live && camera!=null)info.visibility=View.GONE
            refresh()
        }
        refresh()
        if(!granted() && !requested)ask()
    }
    private fun granted()=checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED
    private fun ask(){
        if(requested && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)){
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))
        }else{
            requested=true; prefs.edit().putBoolean("asked",true).apply()
            permission.launch(Manifest.permission.CAMERA)
        }
    }
    private fun denied(){
        info.text=if(shouldShowRequestPermissionRationale(Manifest.permission.CAMERA))"Allow camera to take photos" else "Allow camera in Settings"
        info.visibility=View.VISIBLE
        live=false; refresh()
    }
    override fun onResume(){
        super.onResume()
        if(granted()){if(camera==null)start()} else denied()
    }
    private fun start(){
        info.text="Opening camera…"; info.visibility=View.VISIBLE
        val future=ProcessCameraProvider.getInstance(this)
        future.addListener({
            if(!isDestroyed && !isFinishing && camera==null){
                try{
                    provider=future.get()
                    preview.post {if(!isDestroyed && camera==null)bind()}
                }catch(e:Exception){unavailable(e)}
            }
        },mainExecutor)
    }
    private fun unavailable(e:Exception){
        Log.e("Pose","Camera unavailable",e)
        info.text="Camera unavailable · Retry"; info.visibility=View.VISIBLE
        live=false; refresh()
    }
    private fun bind(){
        val p=provider?:return
        if(!granted()){denied();return}
        if(preview.width==0 || preview.height==0){
            preview.postDelayed({if(!isDestroyed)bind()},80);return
        }
        camera?.cameraInfo?.cameraState?.removeObservers(this)
        p.unbindAll(); camera=null; capture=null; live=false
        info.text="Opening camera…"; info.visibility=View.VISIBLE
        try{
            val back=p.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            val selfie=p.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
            if(!back && !selfie)error("No camera")
            front=selfie && (front || !back)
            swap.visibility=if(back && selfie)View.VISIBLE else View.GONE
            val selector=if(front)CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            val rotation=preview.display.rotation
            val feed=Preview.Builder().setTargetRotation(rotation).build()
            feed.setSurfaceProvider(preview.surfaceProvider)
            val still=ImageCapture.Builder().setTargetRotation(rotation)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
            val group=UseCaseGroup.Builder().addUseCase(feed).addUseCase(still)
            preview.viewPort?.let {group.setViewPort(it)}
            val c=p.bindToLifecycle(this,selector,group.build())
            camera=c; capture=still
            val ci=c.cameraInfo
            val zoom=ci.zoomState.value
            flash.visibility=if(ci.hasFlashUnit())View.VISIBLE else View.GONE
            lens.visibility=if((zoom!=null && zoom.maxZoomRatio>zoom.minZoomRatio) ||
                ci.exposureState.isExposureCompensationSupported)View.VISIBLE else View.GONE
            Log.i("Pose","front=$front flash=${ci.hasFlashUnit()} zoom=${zoom?.minZoomRatio}..${zoom?.maxZoomRatio} exposure=${ci.exposureState.exposureCompensationRange} focus=${ci.isFocusMeteringSupported(focusAt(preview.width/2f,preview.height/2f))}")
            ci.cameraState.observe(this){if(it.error!=null)unavailable(Exception("Camera error ${it.error?.code}"))}
            refresh()
        }catch(e:Exception){unavailable(e)}
    }
    private fun focusAt(x:Float,y:Float)=FocusMeteringAction.Builder(preview.meteringPointFactory.createPoint(x,y)).build()
    private fun meter(x:Float,y:Float){
        val c=camera?:return
        val action=focusAt(x,y)
        if(!c.cameraInfo.isFocusMeteringSupported(action)){message("Tap focus unavailable");return}
        focus.x=x-dp(20); focus.y=y-dp(20)
        focus.visibility=View.VISIBLE
        focus.postDelayed({focus.visibility=View.GONE},1100)
        watch(c.cameraControl.startFocusAndMetering(action))
    }
    private fun watch(f:ListenableFuture<*>){
        f.addListener({
            try{f.get()}catch(e:Exception){
                if(e.cause !is CameraControl.OperationCanceledException && !isDestroyed)message("Camera setting unavailable")
            }
        },mainExecutor)
    }
    private fun refresh(){
        if(!::shutter.isInitialized)return
        label.text=guide.pose.name
        cue.text=guide.pose.let { (it.cue+" "+it.stance).trim() }
        active(toggle,guide.visible); active(grid,guide.grid)
        active(timer,delay>0); timer.text=if(delay==0)"Timer" else "${delay}s"
        active(flash,capture?.flashMode==ImageCapture.FLASH_MODE_ON)
        val running=ticking!=null
        swap.visibility=if(provider==null)View.GONE else swap.visibility
        shutter.text=if(running)"Stop" else if(busy)"…" else ""
        shutter.setTextColor(ink)
        shutter.background=shape(if(running)mint else Color.WHITE,40,mint)
        shutter.contentDescription=if(running)"Cancel timer" else "Take photo"
        enabled(shutter,(live && !busy && camera!=null)||running)
        enabled(swap,!busy && !running && provider!=null)
        enabled(recent,last!=null && !busy && !running)
        enabled(timer,!busy && !running)
        enabled(flash,!busy && !running)
        guide.invalidate()
    }
    private fun select(i:Int){
        index=i; guide.pose=poses[i]; guide.reset()
        prefs.edit().putInt("index",i).apply()
        refresh()
    }
    private fun stopTimer(){
        ticking?.cancel(); ticking=null; count.text=""; refresh()
    }
    private fun shoot(){
        if(ticking!=null){stopTimer();return}
        if(delay==0){save();return}
        ticking=object:CountDownTimer(delay*1000L,150){
            override fun onTick(ms:Long){count.text=((ms+999)/1000).toString()}
            override fun onFinish(){stopTimer();save()}
        }.start()
        refresh()
    }
    private fun save(){
        val still=capture?:return
        if(busy || !live || !granted())return
        busy=true; refresh()
        still.targetRotation=preview.display.rotation
        val v=ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME,"Pose_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Pose Camera")
        }
        val out=ImageCapture.OutputFileOptions.Builder(contentResolver,MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v)
            .setMetadata(ImageCapture.Metadata().apply {isReversedHorizontal=front}).build()
        still.takePicture(out,mainExecutor,object:ImageCapture.OnImageSavedCallback{
            override fun onImageSaved(result:ImageCapture.OutputFileResults){
                busy=false
                last=result.savedUri
                prefs.edit().putString("last",last?.toString()).apply()
                if(!isDestroyed){refresh();message("Saved to Pictures / Pose Camera")}
            }
            override fun onError(e:ImageCaptureException){
                busy=false; Log.e("Pose","Save failed",e)
                if(!isDestroyed){refresh();message("Photo failed. Check storage and retry.")}
            }
        })
    }
    override fun onPause(){stopTimer();super.onPause()}
    override fun onDestroy(){
        camera?.cameraInfo?.cameraState?.removeObservers(this)
        provider?.unbindAll()
        super.onDestroy()
    }
    override fun onSaveInstanceState(out:Bundle){
        super.onSaveInstanceState(out)
        out.putBoolean("front",front); out.putInt("delay",delay)
        out.putString("last",last?.toString()); out.putString("filter",filter)
        out.putBoolean("grid",guide.grid); out.putBoolean("visible",guide.visible)
        out.putBoolean("flip",guide.flip); out.putFloat("opacity",guide.opacity)
        out.putFloat("size",guide.size); out.putFloat("dx",guide.dx); out.putFloat("dy",guide.dy)
    }
    private fun sheet(content:View,full:Boolean=false):Dialog {
        val dialog=Dialog(this,android.R.style.Theme_Material_NoActionBar)
        dialog.setContentView(content)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(if(full)ink else Color.TRANSPARENT))
            setGravity(Gravity.BOTTOM)
            setLayout(match,if(full)match else wrap)
            if(!full)clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        if(Build.VERSION.SDK_INT>=30){
            content.setOnApplyWindowInsetsListener { v,i ->
                val a=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(dp(12)+a.left,dp(10)+if(full)a.top else 0,dp(12)+a.right,dp(10)+a.bottom)
                i
            }
        }
        dialog.show()
        return dialog
    }

    private fun tips(){
        stopTimer()
        val p=guide.pose
        val panel=column().apply {
            background=shape(ink,20)
            setPadding(dp(14),dp(12),dp(14),dp(14))
        }
        lateinit var dialog:Dialog
        panel.addView(row().apply{
            part(words(p.name,17,mint,true),48,3f)
            part(action("Done"){dialog.dismiss()})
        },match,wrap)
        fun section(title:String,body:String){
            panel.addView(words(title,12,mint,true),match,dp(28))
            panel.addView(words(body,15,Color.WHITE).apply {setPadding(0,0,0,dp(12))},match,wrap)
        }
        section("SUBJECT",cue.text.toString())
        val framing=when(p.group){
            "Portrait"->"Shoot at eye level and leave space around the head and hands."
            "Sitting"->"Frame from seated eye level. Include the seat and feet."
            "Couples"->"Keep both people in the same plane. Leave room on the outer edges."
            else->"Shoot at waist height. Keep shoes and fingertips inside the frame."
        }
        section("PHOTOGRAPHER",p.photographer.ifBlank { framing })
        section("GUIDE","Drag or pinch the outline. Flip changes the guide only. Tap to meter where supported.")
        dialog=sheet(ScrollView(this).apply {addView(panel)})
    }

    private fun browse(){
        stopTimer()
        val body=column().apply { setPadding(dp(12),dp(10),dp(12),dp(10)) }
        lateinit var dialog:Dialog
        val headline=words("Poses",22,mint,true).apply { gravity=Gravity.CENTER_VERTICAL }
        body.addView(row().apply{
            part(headline,48,2.6f)
            part(action("Close"){dialog.dismiss()},42)
        },match,wrap)
        val tabs=row()
        val scroller=HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled=false; addView(tabs) }
        body.addView(scroller,match,dp(56))
        val caption=words("",12,muted)
        body.addView(caption,match,dp(30))
        val tiles=GridView(this).apply {
            numColumns=if(landscape)5 else if(resources.configuration.screenWidthDp<340)2 else 3
            horizontalSpacing=dp(8); verticalSpacing=dp(9)
            setPadding(0,dp(6),0,dp(8))
            clipToPadding=false
            selector=android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        }
        body.addView(tiles,LinearLayout.LayoutParams(match,0,1f))
        var shown=poses.indices.filter { poses[it].matches(filter) }
        val adapter=object:BaseAdapter(){
            override fun getCount()=shown.size
            override fun getItem(i:Int)=poses[shown[i]]
            override fun getItemId(i:Int)=shown[i].toLong()
            override fun getView(i:Int,old:View?,parent:ViewGroup):View {
                val p=getItem(i)
                val box=old as? LinearLayout ?: column().apply {
                    addView(Guide(this@MainActivity,p,true),match,dp(114))
                    addView(words("",12,Color.WHITE,true).apply {maxLines=2},match,dp(39))
                    setPadding(dp(3),dp(2),dp(3),dp(4))
                }
                (box.getChildAt(0) as Guide).apply {pose=p;invalidate()}
                (box.getChildAt(1) as TextView).apply {
                    text=p.name; setTextColor(if(index==shown[i])mint else Color.WHITE)
                }
                box.background=shape(panel,16,if(index==shown[i])mint else 0)
                box.contentDescription=p.name+". "+p.cue+" "+p.stance
                return box
            }
        }
        tiles.adapter=adapter
        tiles.setOnItemClickListener { _,_,i,_ ->
            position=tiles.firstVisiblePosition
            select(shown[i]); dialog.dismiss()
        }
        fun update(){
            shown=poses.indices.filter { poses[it].matches(filter) }
            headline.text="Poses  ·  ${shown.size}"
            caption.text=when(filter){
                "Men first","Men","Women","Open"->"Curated picks • Every guide is open to everyone"
                "New"->"200 additions • Tap Tips for camera direction"
                else->"Swipe categories • Tap any guide to use it"
            }
            Catalog.filters.forEachIndexed { i,name -> active(tabs.getChildAt(i) as TextView,name==filter) }
            adapter.notifyDataSetChanged()
            tiles.setSelection(position.coerceIn(shown.indices))
        }
        Catalog.filters.forEach { name ->
            val chip=action(name){filter=name;position=0;update()}.apply {setPadding(dp(16),0,dp(16),0)}
            tabs.addView(chip,LinearLayout.LayoutParams(wrap,dp(42)).apply {rightMargin=dp(6)})
        }
        update()
        dialog=sheet(body,true)
        scroller.post {scroller.scrollTo(tabs.getChildAt(Catalog.filters.indexOf(filter)).left,0)}
    }

    private fun adjustments(overlay:Boolean){
        stopTimer()
        lateinit var dialog:Dialog
        val body=column().apply{
            background=shape(ink,22)
            setPadding(dp(12),dp(10),dp(12),dp(10))
        }
        val header=row()
        header.part(words(if(overlay)"Guide" else "Lens",18,mint,true))
        if(overlay)header.part(action("Reset"){guide.reset();refresh();dialog.dismiss()})
        header.part(action("Done"){dialog.dismiss()}.apply {active(this,true)})
        body.addView(header,match,wrap)
        fun slider(name:String,n:Int,start:Int,format:(Int)->String,change:(Int)->Unit){
            val value=words(format(start),13,mint,true)
            val bar=SeekBar(this).apply {
                max=n;progress=start.coerceIn(0,n)
                contentDescription=name
                thumbTintList=android.content.res.ColorStateList.valueOf(mint)
                progressTintList=thumbTintList
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(b:SeekBar){}
                    override fun onStopTrackingTouch(b:SeekBar){}
                    override fun onProgressChanged(b:SeekBar,i:Int,user:Boolean){
                        if(user){value.text=format(i);change(i);guide.invalidate()}
                    }
                })
            }
            body.addView(row().apply {
                addView(words(name,13,muted),dp(68),dp(44))
                part(bar,46)
                addView(value,dp(56),dp(44))
            },match,wrap)
        }
        if(overlay){
            slider("Opacity",90,(guide.opacity*100).roundToInt()-10,{"${it+10}%"}){guide.opacity=(it+10)/100f}
            slider("Size",140,(guide.size*100).roundToInt()-40,{"${it+40}%"}){guide.size=(it+40)/100f}
            body.addView(words("Drag to move • Pinch to resize • Tap to focus",12,muted),match,dp(30))
        }else{
            val c=camera?:return
            val z=c.cameraInfo.zoomState.value
            if(z!=null && z.maxZoomRatio>z.minZoomRatio){
                slider("Zoom",100,(z.linearZoom*100).roundToInt(),{"$it%"}){
                    watch(c.cameraControl.setLinearZoom(it/100f))
                }
            }
            val e=c.cameraInfo.exposureState
            if(e.isExposureCompensationSupported){
                val r=e.exposureCompensationRange
                slider("Exposure",r.upper-r.lower,e.exposureCompensationIndex-r.lower,
                    {String.format("%+.1f",(it+r.lower)*e.exposureCompensationStep.toFloat())}){
                    watch(c.cameraControl.setExposureCompensationIndex(it+r.lower))
                }
            }
        }
        dialog=sheet(body)
    }

    private fun review(){
        val uri=last?:return
        val body=column().apply{ setPadding(dp(12),dp(10),dp(12),dp(10)) }
        lateinit var dialog:Dialog
        body.addView(row().apply {
            part(words("Saved photo",18,mint,true),48,2f)
            part(action("Close"){dialog.dismiss()})
        },match,wrap)
        val image=ImageView(this).apply {contentDescription="Latest saved JPEG"; scaleType=ImageView.ScaleType.FIT_CENTER}
        body.addView(image,LinearLayout.LayoutParams(match,0,1f))
        body.addView(words("Pictures / Pose Camera",13,muted),match,dp(42))
        dialog=sheet(body,true)
        Thread {
            val bitmap=runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,uri)){ decoder,meta,_ ->
                    decoder.setTargetSampleSize(ceil(max(meta.size.width,meta.size.height)/2048.0).toInt().coerceAtLeast(1))
                }
            }.getOrNull()
            runOnUiThread{
                if(!isDestroyed && dialog.isShowing){
                    if(bitmap!=null)image.setImageBitmap(bitmap)
                    else{dialog.dismiss();message("Saved photo unavailable")}
                }
            }
        }.start()
    }
}
