package com.cyclewidget
import android.os.Bundle
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import kotlinx.coroutines.launch
class MainActivity:ComponentActivity(){
 private lateinit var status:TextView
 private val request=registerForActivityResult(PermissionController.createRequestPermissionResultContract()){refresh()}
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState)
 val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(32,64,32,32)}
 fun label(t:String,size:Float)=TextView(this).apply{text=t;textSize=size;setPadding(0,12,0,12)}
 panel.addView(label("Cycle Widget",28f))
 panel.addView(label("Lee registros de menstruación de Health Connect. Los datos se guardan localmente. Las predicciones son aproximadas y no sirven como anticonceptivo.",16f))
 status=label("Sincronización pendiente",16f);panel.addView(status)
 panel.addView(Button(this).apply{text="Conectar / conceder permisos";setOnClickListener{
 if(HealthConnectClient.getSdkStatus(this@MainActivity)==HealthConnectClient.SDK_AVAILABLE){
 runCatching{request.launch(CycleData.permissions(HealthConnectClient.getOrCreate(this@MainActivity)))}.onFailure{status.text=it.localizedMessage}
 }else status.text="Instala o actualiza Health Connect."
 }})
 panel.addView(Button(this).apply{text="Sincronizar ahora";setOnClickListener{refresh()}})
 panel.addView(Button(this).apply{text="Borrar datos locales y desconectar";setOnClickListener{
 lifecycleScope.launch{
 try{if(HealthConnectClient.getSdkStatus(this@MainActivity)==HealthConnectClient.SDK_AVAILABLE)HealthConnectClient.getOrCreate(this@MainActivity).permissionController.revokeAllPermissions()}
 catch(e:Exception){status.text="Revoca los permisos manualmente"}
 finally{CycleData.clear(this@MainActivity);CycleWidget.render(this@MainActivity)}
 }
 }})
 panel.addView(label("Mantén pulsada la pantalla de inicio → Widgets → Cycle Widget.",16f));setContentView(panel)
 }
 override fun onResume(){super.onResume();refresh()}
 private fun refresh(){lifecycleScope.launch{status.text=try{CycleData.sync(this@MainActivity,true)}catch(e:Exception){"No se pudo sincronizar: ${e.localizedMessage}"};CycleWidget.render(this@MainActivity)}}
}