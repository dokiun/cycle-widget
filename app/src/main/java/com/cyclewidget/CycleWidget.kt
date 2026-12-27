package com.cyclewidget
import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.widget.RemoteViews
import androidx.work.*
import java.util.concurrent.TimeUnit
import kotlin.math.*
class CycleWidget : AppWidgetProvider() {
 override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){render(c);schedule(c)}
 override fun onEnabled(c:Context){schedule(c)}
 override fun onDisabled(c:Context){WorkManager.getInstance(c).cancelUniqueWork("cycle-sync")}
 companion object {
 fun schedule(c:Context){WorkManager.getInstance(c).enqueueUniquePeriodicWork("cycle-sync",ExistingPeriodicWorkPolicy.KEEP,PeriodicWorkRequestBuilder<CycleWorker>(30,TimeUnit.MINUTES).build())}
 fun render(c:Context){
 val manager=AppWidgetManager.getInstance(c)
 val state=CycleData.state(c)
 val image=draw(state)
 for(id in manager.getAppWidgetIds(ComponentName(c,CycleWidget::class.java))){
 val v=RemoteViews(c.packageName,R.layout.widget)
 v.setImageViewBitmap(R.id.cycle_image,image)
 v.setOnClickPendingIntent(R.id.cycle_image,PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
 manager.updateAppWidget(id,v)
 }
 }
 private fun draw(s:CycleData.State?):Bitmap{
 val bitmap=Bitmap.createBitmap(432,432,Bitmap.Config.ARGB_8888)
 val canvas=Canvas(bitmap);val p=Paint(Paint.ANTI_ALIAS_FLAG)
 val white=Color.WHITE;val muted=Color.rgb(210,208,220)
 fun text(t:String,x:Float,y:Float,size:Float,color:Int=white,bold:Boolean=false){
 p.style=Paint.Style.FILL;p.color=color;p.textSize=size;p.textAlign=Paint.Align.CENTER;p.typeface=Typeface.create("sans-serif",if(bold) Typeface.BOLD else Typeface.NORMAL)
 p.setShadowLayer(3f,0f,1f,Color.BLACK);canvas.drawText(t,x,y,p);p.clearShadowLayer()
 }
 if(s==null){text("Mi ciclo",216f,165f,36f,white,true);text("Toca para conectar",216f,216f,26f,muted);text("Health Connect",216f,251f,26f,muted);return bitmap}
 val length=s.length?.coerceAtLeast(1)
 val n=(length?:maxOf(s.day,28)).coerceIn(1,90)
 val ov=length?.minus(14)?.takeIf{it>0}
 val r=minOf(8f,330f/n)
 for(i in 1..n){
 val theta=2*PI*(i-1)/n
 val x=216f+(121*sin(theta)).toFloat();val y=150f-(121*cos(theta)).toFloat()
 val red=(s.duration!=null&&i<=s.duration)||(s.active&&i<=s.day)
 val purple=ov!=null&&i in (ov-5)..(ov+1)
 p.style=Paint.Style.FILL;p.color=when{red->Color.rgb(255,77,103);purple->Color.rgb(183,122,250);else->Color.rgb(155,153,170)}
 p.alpha=if(i<=s.day)255 else 115;canvas.drawCircle(x,y,r,p)
 if(i==s.day){p.alpha=255;p.color=white;p.style=Paint.Style.STROKE;p.strokeWidth=3f;canvas.drawCircle(x,y,r+6,p)}
 }
 text("DÍA DEL CICLO",216f,111f,19f,muted,true);text(s.day.toString(),216f,185f,76f,white,true)
 val phase=when{s.active->"Menstruación";length==null->"Sin promedio aún";s.day>length->"Ciclo prolongado";ov==null->"Fase sin estimar";s.day in (ov-5)..(ov+1)->"Ventana fértil est.";s.day<ov->"Folicular est.";else->"Lútea est."}
 text(phase,216f,218f,19f,muted)
 val nums=listOf(s.length?.toString()?:"—",s.duration?.toString()?:"—",s.shift?.let{if(it>0)"+$it" else "$it"}?:"—")
 val labels=listOf("Ciclo prom.","Período prom.","Últ. variación")
 for(i in 0..2){val x=73f+143f*i;text(nums[i]+" d",x,327f,34f,white,true);text(labels[i],x,354f,17f,muted)}
 val next=length?.let{it+1-s.day}
 text(when{next==null->"Sin predicción disponible";next>0->"Próximo período est.: $next d";next==0->"Período estimado: hoy";else->"Sin nuevo registro: ${-next} d"},216f,392f,20f,white)
 text("Datos: ${s.updated}",216f,418f,15f,muted)
 return bitmap
 }
 }
}
class CycleWorker(c:Context,params:WorkerParameters):CoroutineWorker(c,params){
 override suspend fun doWork():Result=try{CycleData.sync(applicationContext,false);CycleWidget.render(applicationContext);Result.success()}catch(e:Exception){CycleWidget.render(applicationContext);Result.retry()}
}