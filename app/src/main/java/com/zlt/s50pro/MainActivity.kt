package com.zlt.s50pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.*
import java.math.BigInteger
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private val BG=Color(0xFF0D1117); private val SUR=Color(0xFF141923); private val INNER=Color(0xFF0F131C); private val BORDER=Color(0xFF222A3A); private val CYAN=Color(0xFF22D3EE); private val PURPLE=Color(0xFFA855F7); private val GREEN=Color(0xFF10B981); private val AMBER=Color(0xFFF59E0B); private val RED=Color(0xFFEF4444)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme(colorScheme=darkColorScheme(background=BG,surface=SUR,primary=CYAN)){App()}}}}

class RouterApi {
 private val jar=object:CookieJar{private val cookies=mutableListOf<Cookie>();override fun saveFromResponse(url:HttpUrl,cookies:List<Cookie>){this.cookies.removeAll{it.matches(url)};this.cookies.addAll(cookies)};override fun loadForRequest(url:HttpUrl)=cookies.filter{it.matches(url)}}
 private val client=OkHttpClient.Builder().cookieJar(jar).connectTimeout(7,TimeUnit.SECONDS).readTimeout(10,TimeUnit.SECONDS).writeTimeout(10,TimeUnit.SECONDS).build()
 var user="admin";var pass="admin";var sid=""
 suspend fun post(d:JSONObject)=withContext(Dispatchers.IO){val r=Request.Builder().url("http://192.168.8.1/cgi-bin/http.cgi").header("X-Requested-With","XMLHttpRequest").post(d.toString().toRequestBody("application/x-www-form-urlencoded; charset=UTF-8".toMediaType())).build();JSONObject(client.newCall(r).execute().use{it.body?.string().orEmpty()})}
 private fun hash(s:String)=MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString(""){"%02x".format(it)}
 suspend fun login(){val token=post(JSONObject().put("cmd",232).put("method","GET").put("language","EN").put("sessionId",sid)).optString("token");val r=post(JSONObject().put("cmd",100).put("method","POST").put("sessionId",sid).put("username",user).put("passwd",hash(token+pass)).put("isAutoUpgrade","0").put("subcmd",0).put("language","EN"));sid=r.optString("sessionId",sid)}
 suspend fun cmd(d:JSONObject):JSONObject{d.put("language","EN").put("sessionId",sid);var r=post(d);if(r.optString("message")=="NO_AUTH"){login();d.put("sessionId",sid);r=post(d)};return r}
 suspend fun v2(a:String,p:Map<String,String> = emptyMap(),body:String?=null)=withContext(Dispatchers.IO){val u=HttpUrl.Builder().scheme("http").host("192.168.8.1").port(90).addPathSegments("cgi-bin/control").addQueryParameter("action",a).apply{if(a !in listOf("status","ip","ping","profile_list"))addQueryParameter("token","s50");p.forEach{(k,v)->addQueryParameter(k,v)}}.build();val req=Request.Builder().url(u).apply{if(body!=null)post(body.toRequestBody("text/plain; charset=UTF-8".toMediaType()))else get()}.build();client.newCall(req).execute().use{it.body?.string().orEmpty()}}
}

@Composable private fun App(){val ctx=androidx.compose.ui.platform.LocalContext.current;val pref=remember{ctx.getSharedPreferences("router",0)};val api=remember{RouterApi()};val scope=rememberCoroutineScope();var user by remember{mutableStateOf(pref.getString("zlt_user","admin")!!)};var pass by remember{mutableStateOf(pref.getString("zlt_pass","admin")!!)};var sidSaved by remember{mutableStateOf(pref.getString("zlt_sid","")!!)};var tab by remember{mutableIntStateOf(0)};var status by remember{mutableStateOf("Offline")};var info by remember{mutableStateOf("Connect to 192.168.8.1")};var d133 by remember{mutableStateOf(JSONObject())};var d205 by remember{mutableStateOf(JSONObject())};var sys by remember{mutableStateOf(JSONObject())};var signal by remember{mutableIntStateOf(0)};var bands by remember{mutableStateOf(setOf<Int>())};var clients by remember{mutableStateOf(emptyList<Pair<JSONObject,String>>())};var vstat by remember{mutableStateOf(JSONObject())};var vip by remember{mutableStateOf(JSONObject())};var ping by remember{mutableStateOf("—")};var profiles by remember{mutableStateOf("[]")};var messages by remember{mutableStateOf("Load inbox/outbox")};var poll by remember{mutableIntStateOf(pref.getInt("poll",3000))};var settings by remember{mutableStateOf(false)};var phone by remember{mutableStateOf("")};var sms by remember{mutableStateOf("")};var link by remember{mutableStateOf("")};var pname by remember{mutableStateOf("")};var logs by remember{mutableStateOf(listOf("Ready"))}
 suspend fun refresh()=coroutineScope{try{api.user=user;api.pass=pass;api.sid=sidSaved;if(api.sid.isBlank())api.login();val a=async{api.cmd(JSONObject().put("cmd",133).put("method","GET"))};val b=async{api.cmd(JSONObject().put("cmd",205).put("method","GET"))};val c=async{api.cmd(JSONObject().put("cmd",113).put("method","GET"))};val d=async{api.cmd(JSONObject().put("cmd",207).put("method","GET"))};d133=a.await();d205=b.await();signal=c.await().optInt("signal_lvl");sys=d.await();sidSaved=api.sid;pref.edit().putString("zlt_sid",api.sid).apply();status="Connected";info=d133.optString("operator","ZLT S50")+" · "+d133.optString("wan_ip",d133.optString("ip",""));val ls=api.cmd(JSONObject().put("cmd",161).put("method","GET")).optString("band_4g_mask","0");bands=setOf(1,3,5,8,38,40,41).filter{runCatching{BigInteger(ls,16).testBit(it-1)}.getOrDefault(false)}.toSet();val one=async{api.cmd(JSONObject().put("cmd",224).put("method","GET"))};val two=async{api.cmd(JSONObject().put("cmd",225).put("method","GET"))};clients=listOf(one.await() to "2.4G",two.await() to "5G").flatMap{(j,band)->val ar=j.optJSONArray(if(band=="2.4G")"wlan24g_wifi_info" else "wlan5g_wifi_info")?:JSONArray();(0 until ar.length()).map{(ar.getJSONObject(it) to band)}};vstat=runCatching{JSONObject(api.v2("status"))}.getOrDefault(JSONObject());vip=runCatching{JSONObject(api.v2("ip"))}.getOrDefault(JSONObject());ping=runCatching{JSONObject(api.v2("ping")).optString("ping")}.getOrDefault("—");profiles=api.v2("profile_list")}catch(e:Exception){status="Offline";info=e.message?:"Router unavailable"}}
 LaunchedEffect(Unit){while(true){refresh();delay(poll.toLong())}}
 Scaffold(containerColor=BG,topBar={Column(Modifier.fillMaxWidth().background(SUR).padding(14.dp)){Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("ZLT S50 PRO",color=CYAN,fontWeight=FontWeight.Bold);Text(info,color=Color.Gray,fontSize=11.sp)};Text("● $status",color=if(status=="Connected")GREEN else RED);TextButton(onClick={scope.launch{refresh()}}){Text("↻",color=CYAN)};TextButton(onClick={settings=true}){Text("⚙",color=CYAN)};TextButton(onClick={scope.launch{runCatching{api.cmd(JSONObject().put("cmd",6).put("method","POST").put("rebootType",1))}.onSuccess{info="Reboot requested"}}}){Text("⏻",color=RED)}};Row(verticalAlignment=Alignment.CenterVertically){Text("LTE ",color=Color.Gray);repeat(5){i->Box(Modifier.padding(2.dp).width(7.dp).height((8+i*3).dp).background(if(i<signal)CYAN else BORDER,RoundedCornerShape(2.dp)))};listOf(1000,2000,3000,5000).forEach{TextButton(onClick={poll=it;pref.edit().putInt("poll",it).apply()}){Text("${it/1000}s",color=if(poll==it)CYAN else Color.Gray,fontSize=10.sp)}}}}},bottomBar={NavigationBar(containerColor=SUR){listOf("Dashboard","Clients","SMS","V2Ray").forEachIndexed{i,n->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Text(listOf("◈","⌘","✉","⌁")[i])},label={Text(n,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=CYAN,selectedTextColor=CYAN,indicatorColor=INNER,unselectedTextColor=Color.Gray))}}}){padding->Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){when(tab){0->Dash(d133,d205,sys,bands,{b->bands=if(b in bands)bands-b else bands+b},{scope.launch{runCatching{api.cmd(JSONObject().put("cmd",161).put("method","POST").put("band3gRadio","0").put("band4gRadio","1").put("lock3gBand","").put("lock4gBand",bands.fold(BigInteger.ZERO){x,n->x.setBit(n-1)}.toString(16).uppercase()))};info="Band lock saved"}});1->ClientScreen(clients,scope,api,{info=it});2->SmsScreen(scope,api,{messages=it},messages,{phone=it},phone,{sms=it},sms);else->V2Screen(scope,api,vstat,vip,ping,profiles,logs,{logs=(logs+it).takeLast(50)},{link=it},link,{pname=it},pname)}}}
 if(settings)AlertDialog(onDismissRequest={settings=false},containerColor=SUR,title={Text("Router login",color=CYAN)},text={Column{Field("Username",user){user=it};Field("Password",pass){pass=it}}},confirmButton={TextButton(onClick={settings=false;pref.edit().putString("zlt_user",user).putString("zlt_pass",pass).apply();api.sid="";scope.launch{refresh()}}){Text("Save",color=CYAN)}})
}
@Composable private fun BoxCard(title:String,content:@Composable ColumnScope.()->Unit){Column(Modifier.fillMaxWidth().background(SUR,RoundedCornerShape(14.dp)).border(1.dp,BORDER,RoundedCornerShape(14.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(title.uppercase(),color=CYAN,fontSize=12.sp,fontWeight=FontWeight.Bold);content()}}
@Composable private fun Metric(label:String,value:String,color:Color=CYAN){Column(Modifier.width(110.dp).background(INNER,RoundedCornerShape(9.dp)).padding(10.dp)){Text(label,color=Color.Gray,fontSize=9.sp);Text(value.ifBlank{"—"},color=color,fontWeight=FontWeight.Bold,fontSize=18.sp)}}
@Composable private fun Dash(a:JSONObject,b:JSONObject,s:JSONObject,bands:Set<Int>,toggle:(Int)->Unit,save:()->Unit){BoxCard("Live telemetry") {Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("SINR",b.optString("SINR"));Metric("RSRP",b.optString("RSRP"),PURPLE)};Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("RSRQ",b.optString("RSRQ"));Metric("CPU",s.optString("cpu_usage"),AMBER)};Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Download",a.optString("dlSpeed"));Metric("Upload",a.optString("ulSpeed"),PURPLE)};Text("WAN ${a.optString("wan_ip")} · uptime ${a.optString("uptime")}",color=Color.LightGray,fontSize=12.sp);Text("PCI ${b.optString("PCI")} · Cell ${b.optString("CELL_ID")} · Band ${b.optString("currentband")} · CA ${b.optString("CA_COMBINATION")}",color=Color.Gray,fontSize=11.sp);Text("Memory ${s.optString("memoryFree")} · Firmware ${s.optString("real_fwversion")}",color=Color.Gray,fontSize=11.sp)};BoxCard("4G BAND LOCK") {Row {listOf(1,3,5,8,38,40,41).forEach{n->Row(verticalAlignment=Alignment.CenterVertically){Checkbox(n in bands,{toggle(n)},colors=CheckboxDefaults.colors(checkedColor=CYAN));Text("B$n",color=Color.White,fontSize=10.sp)}}};Button(onClick=save){Text("Apply bands")}}}
@Composable private fun ClientScreen(clients:List<Pair<JSONObject,String>>,scope:kotlinx.coroutines.CoroutineScope,api:RouterApi,toast:(String)->Unit){
 BoxCard("Connected Wi-Fi clients") {
  clients.forEach { (root,band) ->
   val array=root.optJSONArray(if(band=="2.4G") "wlan24g_wifi_info" else "wlan5g_wifi_info") ?: JSONArray()
   for(i in 0 until array.length()) {
    val c=array.optJSONObject(i) ?: JSONObject()
    Row(verticalAlignment=Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) {
      Text(c.optString("user","Device"),color=Color.White)
      Text("$band · ${c.optString("ip")} · ${c.optString("mac")}",color=Color.Gray,fontSize=10.sp)
      Text("${c.optString("ssid")} · RSSI ${c.optString("rssi")} · tx ${c.optString("txrate")} rx ${c.optString("rxrate")}",color=CYAN,fontSize=10.sp)
     }
     TextButton(onClick={ scope.launch {
      try {
       val sub=if(band=="2.4G") "1" else "0"
       val old=api.cmd(JSONObject().put("cmd",278).put("method","GET").put("subcmd",sub)).optJSONObject("datas") ?: JSONObject()
       val previous=old.optJSONArray("maclist") ?: JSONArray(); val next=JSONArray()
       for(k in 0 until previous.length()) next.put(previous.getJSONObject(k))
       next.put(JSONObject().put("mac",c.optString("mac")).put("remarks",c.optString("user")))
       api.cmd(JSONObject().put("cmd",278).put("method","POST").put("subcmd",sub).put("macfilter","deny").put("maclist",next))
       toast("Blocked ${c.optString("mac")}")
      } catch(e:Exception) { toast(e.message ?: "Block failed") }
     } }) { Text("Block",color=RED) }
    }
   }
  }
 }
 BoxCard("Blacklist / manual block") {
  var mac by remember { mutableStateOf("") }
  Field("Manual MAC address",mac) { mac=it }
  Button(onClick={ scope.launch {
   try {
    val old=api.cmd(JSONObject().put("cmd",278).put("method","GET").put("subcmd","1")).optJSONObject("datas") ?: JSONObject()
    val previous=old.optJSONArray("maclist") ?: JSONArray(); val next=JSONArray()
    for(i in 0 until previous.length()) next.put(previous.get(i))
    next.put(JSONObject().put("mac",mac).put("remarks","Manual"))
    api.cmd(JSONObject().put("cmd",278).put("method","POST").put("subcmd","1").put("macfilter","deny").put("maclist",next))
    toast("MAC blocked")
   } catch(e:Exception) { toast(e.message ?: "Failed") }
  } }) { Text("Block MAC") }
  Text("Blacklist entries are managed on the router.",color=Color.Gray,fontSize=10.sp)
 }
}

@Composable private fun SmsScreen(scope:kotlinx.coroutines.CoroutineScope,api:RouterApi,update:(String)->Unit,result:String,phone:(String)->Unit,number:String,sms:(String)->Unit,text:String){
 var box by remember { mutableIntStateOf(0) }; var page by remember { mutableIntStateOf(1) }
 BoxCard("SMS center") {
  Row {
   TextButton(onClick={box=0}) { Text("Inbox",color=CYAN) }
   TextButton(onClick={box=1}) { Text("Outbox",color=CYAN) }
   TextButton(onClick={page=(page-1).coerceAtLeast(1)}) { Text("‹",color=CYAN) }
   Text("Page $page",Modifier.padding(top=12.dp),color=Color.White)
   TextButton(onClick={page++}) { Text("›",color=CYAN) }
  }
  Row {
   TextButton(onClick={ scope.launch {
    try { val r=api.cmd(JSONObject().put("cmd",12).put("method","GET").put("page_num",page).put("subcmd",box)); update(r.optString("sms_list",r.toString())) }
    catch(e:Exception) { update(e.message ?: "Load failed") }
   } }) { Text("Load",color=CYAN) }
   TextButton(onClick={ scope.launch {
    try { api.cmd(JSONObject().put("cmd",12).put("method","POST").put("index","READ ALL")); update("Marked all read") }
    catch(e:Exception) { update(e.message ?: "Failed") }
   } }) { Text("Mark all read",color=CYAN) }
  }
  Text(result,color=Color.LightGray,fontSize=11.sp)
  TextButton(onClick={ scope.launch {
   try { api.cmd(JSONObject().put("cmd",14).put("method","POST").put("index","DELETE ALL").put("subcmd",box)); update("Deleted all") }
   catch(e:Exception) { update(e.message ?: "Failed") }
  } }) { Text("Delete all",color=RED) }
 }
 BoxCard("New SMS") {
  Field("Phone number",number) { phone(it) }
  Field("Message",text) { sms(it) }
  Button(onClick={ scope.launch {
   try { val encoded=android.util.Base64.encodeToString(text.toByteArray(Charsets.UTF_8),android.util.Base64.NO_WRAP); api.cmd(JSONObject().put("cmd",13).put("method","POST").put("phoneNo",number).put("content",encoded)); update("SMS sent") }
   catch(e:Exception) { update(e.message ?: "Send failed") }
  } }) { Text("Send") }
 }
}
@Composable private fun V2Screen(scope:kotlinx.coroutines.CoroutineScope,api:RouterApi,s:JSONObject,ip:JSONObject,ping:String,profiles:String,logs:List<String>,log:(String)->Unit,setLink:(String)->Unit,link:String,setName:(String)->Unit,name:String){val running=s.optString("xray")=="running";val udp=s.optString("udp")=="1";BoxCard("V2Ray · Xray") {Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("STATUS",if(running)"Connected" else s.optString("xray","—"),if(running)GREEN else RED);Metric("TUNNEL",if(running&&!udp)"TCP Only" else s.optString("tun2socks","—"),if(running&&!udp)AMBER else CYAN)};Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("IP / COUNTRY",ip.optString("ip")+" / "+ip.optString("country"));Metric("PING",ping,AMBER)};Text("${s.optString("protocol")} · ${s.optString("network")} · ${s.optString("server")}",color=Color.Gray,fontSize=10.sp);Row{listOf("start","stop","restart","ping").forEach{a->TextButton(onClick={scope.launch{runCatching{api.v2(a)}.onSuccess{log("$a: $it")}.onFailure{log(it.message?:"Error")}}}){Text(a.uppercase(),color=CYAN,fontSize=10.sp)}}};Row(verticalAlignment=Alignment.CenterVertically){Text("UDP",color=Color.White);Switch(udp,{v->scope.launch{runCatching{api.v2(if(v)"udp_on" else "udp_off")}.onFailure{log(it.message?:"Failed")}}})};Row{Text("Auto-start ${s.optString("autostart")}",color=Color.White);TextButton(onClick={scope.launch{runCatching{api.v2(if(s.optString("autostart")=="1")"autostart_off" else "autostart_on")}.onSuccess{log("Auto-start changed")}}}){Text("Toggle",color=CYAN)}}};BoxCard("Import profile") {Field("Name",name,setName);Field("Paste vless://, vmess:// or trojan:// link",link){setLink(it);if(it.contains('#'))setName(it.substringAfter('#'))};Button(onClick={scope.launch{runCatching{api.v2("apply",mapOf("name" to name),link)}.onSuccess{log("Profile imported")}.onFailure{log(it.message?:"Import failed")}}}){Text("Apply")}};BoxCard("Saved profiles") {Text(profiles.take(1500),color=Color.LightGray,fontSize=10.sp)};BoxCard("Activity log") {logs.takeLast(10).forEach{Text("› $it",color=Color.Gray,fontSize=11.sp)}}}
@Composable private fun Field(label:String,value:String,onValue:(String)->Unit){Column(Modifier.fillMaxWidth().padding(vertical=4.dp)){Text(label,color=Color.Gray,fontSize=10.sp);BasicTextField(value,onValue,Modifier.fillMaxWidth().background(INNER,RoundedCornerShape(8.dp)).padding(10.dp),textStyle=androidx.compose.ui.text.TextStyle(color=Color.White,fontSize=14.sp),decorationBox={inner->if(value.isEmpty())Text(label,color=Color.DarkGray);inner()})}}
