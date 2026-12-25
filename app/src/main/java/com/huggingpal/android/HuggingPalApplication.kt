package com.huggingpal.android
import android.app.Application
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.net.Uri
import android.os.Build
import com.huggingpal.android.data.*
import com.huggingpal.android.security.SecretStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
class HuggingPalApplication:Application() {
 lateinit var container:AppContainer;private set
 private val appScope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 override fun onCreate(){
  super.onCreate();container=AppContainer(this)
  val receiver=object:BroadcastReceiver(){
   override fun onReceive(context:Context,intent:Intent){
    if(intent.action!=DownloadManager.ACTION_DOWNLOAD_COMPLETE)return
    val id=intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1L);if(id<0)return
    val manager=getSystemService(DOWNLOAD_SERVICE) as DownloadManager
    val cursor:Cursor?=manager.query(DownloadManager.Query().setFilterById(id))
    cursor?.use { c->
     if(!c.moveToFirst())return@use
     val si=c.getColumnIndex(DownloadManager.COLUMN_STATUS);val ui=c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
     val status=if(si>=0)c.getInt(si) else -1;val local=if(ui>=0)c.getString(ui) else null
     appScope.launch {
      val model=container.database.modelDao().findByDownloadId(id)?:return@launch
      if(status==DownloadManager.STATUS_SUCCESSFUL&&!local.isNullOrBlank()){
       val path=Uri.parse(local).path
       container.database.modelDao().updateDownload(model.id,path.orEmpty(),true,"Complete",null)
      }else container.database.modelDao().updateDownload(model.id,"",false,"Failed",null)
     }
    }
   }
  }
  val filter=IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
  if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED)
  else @Suppress("DEPRECATION") registerReceiver(receiver,filter)
 }
}
class AppContainer(context:Context){
 val database=AppDatabase.create(context)
 val preferences=AppPreferences(context)
 val secrets=SecretStore(context)
 val huggingFace=HuggingFaceClient()
 val internetTools=InternetTools()
 val remoteAi=OpenAiCompatibleClient()
}