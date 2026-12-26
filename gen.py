import os
F={}
F['settings.gradle']=r'''pluginManagement{repositories{google();mavenCentral();gradlePluginPortal()}}
dependencyResolutionManagement{repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS);repositories{google();mavenCentral()}}
rootProject.name='akowd-voice'
include ':app'
'''
F['build.gradle']=r'''plugins{
 id 'com.android.application' version '8.5.2' apply false
 id 'org.jetbrains.kotlin.android' version '2.0.20' apply false
 id 'com.google.gms.google-services' version '4.4.2' apply false
}
'''
F['gradle.properties']='org.gradle.jvmargs=-Xmx2g\nandroid.useAndroidX=true\n'
F['app/build.gradle']=r'''plugins{
 id 'com.android.application'
 id 'org.jetbrains.kotlin.android'
 id 'com.google.gms.google-services'
}
def ks=System.getenv('KEYSTORE_PATH')
android{
 namespace 'com.akowd.voice'
 compileSdk 35
 defaultConfig{applicationId 'com.akowd.voice';minSdk 26;targetSdk 35;versionCode 1;versionName '1.0.0'}
 signingConfigs{release{if(ks){storeFile file(ks);storePassword System.getenv('KEYSTORE_PASSWORD');keyAlias System.getenv('KEY_ALIAS');keyPassword System.getenv('KEY_PASSWORD')}}}
 buildTypes{release{minifyEnabled true;shrinkResources true;proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'),'proguard-rules.pro';signingConfig ks?signingConfigs.release:signingConfigs.debug}}
 compileOptions{sourceCompatibility JavaVersion.VERSION_17;targetCompatibility JavaVersion.VERSION_17}
 kotlinOptions{jvmTarget='17'}
}
dependencies{
 implementation platform('com.google.firebase:firebase-bom:33.5.1')
 implementation 'com.google.firebase:firebase-auth-ktx'
 implementation 'com.google.firebase:firebase-firestore-ktx'
 implementation 'io.getstream:stream-webrtc-android:1.3.10'
 implementation 'androidx.core:core-ktx:1.13.1'
}
'''
F['app/proguard-rules.pro']='-keep class org.webrtc.** { *; }\n-dontwarn org.webrtc.**\n'
F['app/google-services.json']=r'''{"project_info":{"project_number":"420980606910","project_id":"akowd-voice","storage_bucket":"akowd-voice.firebasestorage.app"},"client":[{"client_info":{"mobilesdk_app_id":"1:420980606910:android:f7a940650e1436ba81dbef","android_client_info":{"package_name":"com.akowd.voice"}},"oauth_client":[],"api_key":[{"current_key":"AIzaSyADJcQXzUOIcThNrvrlliFgDQY1cbZ_EPA"}],"services":{"appinvite_service":{"other_platform_oauth_client":[]}}}],"configuration_version":"1"}
'''
F['app/src/main/AndroidManifest.xml']=r'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
 <uses-permission android:name="android.permission.INTERNET"/>
 <uses-permission android:name="android.permission.RECORD_AUDIO"/>
 <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS"/>
 <uses-permission android:name="android.permission.VIBRATE"/>
 <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
 <application android:label="عكود" android:icon="@mipmap/ic_launcher" android:theme="@style/Theme.Akowd" android:supportsRtl="true" android:allowBackup="false">
  <activity android:name=".MainActivity" android:exported="true" android:screenOrientation="portrait">
   <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
  </activity>
 </application>
</manifest>
'''
F['app/src/main/res/values/themes.xml']=r'''<resources><style name="Theme.Akowd" parent="android:Theme.Material.Light.NoActionBar"><item name="android:windowLightStatusBar">true</item><item name="android:statusBarColor">#F7F8FA</item><item name="android:navigationBarColor">#F7F8FA</item><item name="android:fontFamily">sans</item></style></resources>
'''
F['app/src/main/res/drawable/ic_launcher_foreground.xml']=r'''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><path android:fillColor="#0B7A55" android:pathData="M54,54m-40,0a40,40 0,1 1,80 0a40,40 0,1 1,-80 0"/><path android:fillColor="#FFFFFF" android:pathData="M38,34h9l4,14 -6,5c4,7 9,12 16,16l5,-6 14,4v9c0,3 -2,5 -5,5C55,79 29,53 33,39c0,-3 2,-5 5,-5z"/></vector>
'''
F['app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml']=r'''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@android:color/white"/><foreground android:drawable="@drawable/ic_launcher_foreground"/></adaptive-icon>
'''
F['firestore.rules']=r'''rules_version='2';
service cloud.firestore{
 match /databases/{db}/documents{
  function signed(){return request.auth!=null;}
  match /users/{uid}{
   allow get,create,update: if signed() && request.auth.uid==uid;
   allow list,delete: if false;
   match /contacts/{number}{allow read,write: if signed() && request.auth.uid==uid;}
  }
  match /numbers/{number}{
   allow get: if signed();
   allow create: if signed() && request.resource.data.uid==request.auth.uid && number.size()==10;
   allow list,update,delete: if false;
  }
  match /calls/{callId}{
   allow create: if signed() && request.resource.data.callerUid==request.auth.uid;
   allow get,list,update: if signed() && (resource.data.callerUid==request.auth.uid || resource.data.calleeUid==request.auth.uid);
   allow delete: if false;
   match /{sub}/{doc}{
    allow read,create: if signed() && (get(/databases/$(db)/documents/calls/$(callId)).data.callerUid==request.auth.uid || get(/databases/$(db)/documents/calls/$(callId)).data.calleeUid==request.auth.uid);
    allow update,delete: if false;
   }
  }
 }
}
'''
F['firebase.json']=r'''{"firestore":{"rules":"firestore.rules"}}
'''
F['.gitignore']='*.iml\n.gradle/\n/build/\napp/build/\nlocal.properties\n*.keystore\n*.jks\n'
F['.github/workflows/build.yml']=r'''name: Build APK
on:
 push:
  branches: [main]
 workflow_dispatch:
permissions:
 contents: write
jobs:
 build:
  runs-on: ubuntu-latest
  steps:
   - uses: actions/checkout@v4
   - uses: actions/setup-java@v4
     with:
      distribution: temurin
      java-version: '17'
   - uses: gradle/actions/setup-gradle@v4
     with:
      gradle-version: '8.7'
   - name: Prepare signing
     env:
      KS_B64: ${{ secrets.KEYSTORE_BASE64 }}
     run: |
      if [ -n "$KS_B64" ]; then echo "$KS_B64" | base64 -d > "$RUNNER_TEMP/akowd.jks"; echo "KEYSTORE_PATH=$RUNNER_TEMP/akowd.jks" >> "$GITHUB_ENV"; fi
   - name: Build signed release APK
     env:
      KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
      KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
      KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
     run: gradle assembleRelease --stacktrace
   - name: Rename APK
     run: cp app/build/outputs/apk/release/app-release.apk akowd-voice.apk
   - uses: actions/upload-artifact@v4
     with:
      name: akowd-voice-apk
      path: akowd-voice.apk
   - name: Publish release
     if: github.event_name == 'workflow_dispatch'
     uses: softprops/action-gh-release@v2
     with:
      tag_name: v1.0.0
      name: عكود 1.0.0
      files: akowd-voice.apk
'''
F['README.md']=r'''# عكود

تطبيق مكالمات صوتية فقط عبر الإنترنت. يحصل كل مستخدم تلقائيًا على رقم فريد من 10 أرقام، ويمكنه إضافة الأشخاص بأرقامهم والاتصال بهم.

## التقنية
- Android (Kotlin)
- WebRTC للصوت مع إلغاء الصدى وكتم الضوضاء وضبط الكسب التلقائي وOpus
- Firebase Authentication (دخول مجهول)
- Cloud Firestore للإشارة (signaling) والأرقام وجهات الاتصال
- مشروع Firebase: `akowd-voice` (الخطة المجانية Spark)

## البناء
يُبنى APK موقّع عبر GitHub Actions (`.github/workflows/build.yml`) ويُرفق في Releases عند التشغيل اليدوي. لتوقيع إصدار ثابت عبر الإصدارات، أضف أسرار المستودع: `KEYSTORE_BASE64` و`KEYSTORE_PASSWORD` و`KEY_ALIAS` و`KEY_PASSWORD`؛ بدونها يُوقّع بمفتاح debug.

## ملاحظات
- يجب أن يكون التطبيق مفتوحًا لاستقبال المكالمات (لا توجد Cloud Functions في الخطة المجانية لإرسال تنبيهات FCM من الخادم).
- الاتصال يعتمد على خوادم STUN العامة؛ الشبكات الصارمة قد تحتاج TURN.
- قواعد الأمان في `firestore.rules`.
'''
F['app/src/main/java/com/akowd/voice/MainActivity.kt']=r'''package com.akowd.voice
import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule
import java.security.SecureRandom
class MainActivity:Activity(){
 private val auth get()=FirebaseAuth.getInstance()
 private val db get()=FirebaseFirestore.getInstance()
 private var uid="";private var myNumber=""
 private lateinit var status:TextView;private lateinit var myNum:TextView;private lateinit var dial:EditText
 private lateinit var contactName:EditText;private lateinit var contactNum:EditText;private lateinit var contactsBox:LinearLayout
 private lateinit var callPanel:LinearLayout;private lateinit var callTitle:TextView;private lateinit var acceptBtn:Button
 private var factory:PeerConnectionFactory?=null;private var pc:PeerConnection?=null
 private var localTrack:AudioTrack?=null;private var audioSource:AudioSource?=null
 private var callRef:DocumentReference?=null;private var isCaller=false;private var inCall=false;private var muted=false;private var speaker=false
 private var listeners=mutableListOf<ListenerRegistration>()
 private var incomingDoc:DocumentSnapshot?=null;private var ringtone:Ringtone?=null
 private var pending:(()=>Unit)?=null
 private val green=Color.rgb(11,122,85);private val dark=Color.rgb(20,28,36);private val gray=Color.rgb(100,112,125)
 override fun onCreate(b:Bundle?){
  super.onCreate(b);window.decorView.layoutDirection=View.LAYOUT_DIRECTION_RTL;buildUi();signIn()
 }
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun bg(c:Int,r:Int=16)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat()}
 private fun label(t:String,s:Float=16f,c:Int=dark,bold:Boolean=false)=TextView(this).apply{text=t;textSize=s;setTextColor(c);if(bold)typeface=Typeface.DEFAULT_BOLD}
 private fun btn(t:String,c:Int=green)=Button(this).apply{text=t;textSize=16f;setTextColor(Color.WHITE);background=bg(c);isAllCaps=false;setPadding(dp(16),dp(12),dp(16),dp(12))}
 private fun input(h:String,phone:Boolean=false)=EditText(this).apply{hint=h;textSize=17f;setTextColor(dark);background=bg(Color.WHITE);setPadding(dp(16),dp(14),dp(16),dp(14));if(phone){inputType=InputType.TYPE_CLASS_PHONE;gravity=Gravity.CENTER;textDirection=View.TEXT_DIRECTION_LTR}}
 private fun lp(top:Int=10)=LinearLayout.LayoutParams(-1,-2).apply{setMargins(0,dp(top),0,0)}
 private fun buildUi(){
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(24),dp(20),dp(24));setBackgroundColor(Color.rgb(247,248,250))}
  root.addView(label("عكود",34f,green,true))
  root.addView(label("مكالمات صوتية عبر الإنترنت",16f,gray))
  val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=bg(Color.WHITE,20);setPadding(dp(18),dp(18),dp(18),dp(18))}
  card.addView(label("رقمي",14f,gray,true))
  myNum=label("جارٍ إنشاء رقمك…",28f,dark,true).apply{textDirection=View.TEXT_DIRECTION_LTR;gravity=Gravity.CENTER}
  card.addView(myNum,lp(6))
  card.addView(btn("نسخ رقمي",Color.rgb(52,64,84)).apply{setOnClickListener{
   if(myNumber.isNotEmpty()){(getSystemService(Context.CLIPBOARD_SERVICE)as ClipboardManager).setPrimaryClip(ClipData.newPlainText("akowd",myNumber));toast("تم نسخ رقمك")}
  }},lp(10))
  root.addView(card,lp(20))
  status=label("جارٍ الاتصال…",15f,gray);root.addView(status,lp(14))
  callPanel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=bg(Color.rgb(232,245,239),20);setPadding(dp(18),dp(18),dp(18),dp(18));visibility=View.GONE}
  callTitle=label("",20f,dark,true);callPanel.addView(callTitle)
  acceptBtn=btn("قبول المكالمة").apply{setOnClickListener{acceptCall()}}
  callPanel.addView(acceptBtn,lp(12))
  val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
  row.addView(btn("كتم",Color.rgb(52,64,84)).apply{setOnClickListener{toggleMute(this)}},LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(0,0,dp(6),0)})
  row.addView(btn("مكبر الصوت",Color.rgb(52,64,84)).apply{setOnClickListener{toggleSpeaker(this)}},LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(6),0,0,0)})
  callPanel.addView(row,lp(10))
  callPanel.addView(btn("إنهاء",Color.rgb(198,40,40)).apply{setOnClickListener{endCall(true)}},lp(10))
  root.addView(callPanel,lp(16))
  root.addView(label("اتصال برقم",18f,dark,true),lp(24))
  dial=input("رقم من 10 أرقام",true);root.addView(dial,lp(8))
  root.addView(btn("اتصال").apply{setOnClickListener{withMic{startCall(dial.text.toString().trim())}}},lp(10))
  root.addView(label("إضافة شخص برقمه",18f,dark,true),lp(26))
  contactName=input("الاسم");root.addView(contactName,lp(8))
  contactNum=input("رقم عكود (10 أرقام)",true);root.addView(contactNum,lp(8))
  root.addView(btn("إضافة",Color.rgb(52,64,84)).apply{setOnClickListener{addContact()}},lp(10))
  root.addView(label("الأشخاص",18f,dark,true),lp(26))
  contactsBox=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(contactsBox,lp(8))
  setContentView(ScrollView(this).apply{addView(root)})
 }
 private fun toast(t:String)=Toast.makeText(this,t,Toast.LENGTH_SHORT).show()
 private fun setStatus(t:String){runOnUiThread{status.text=t}}
 private fun signIn(){
  val cur=auth.currentUser
  if(cur!=null){uid=cur.uid;ensureNumber();return}
  auth.signInAnonymously().addOnSuccessListener{uid=it.user!!.uid;ensureNumber()}.addOnFailureListener{setStatus("تعذر تسجيل الدخول: "+it.message)}
 }
 private fun ensureNumber(attempt:Int=0){
  db.collection("users").document(uid).get().addOnSuccessListener{doc->
   val existing=doc.getString("number")
   if(existing!=null){myNumber=existing;onReady()}
   else{
    val candidate="7"+String.format("%09d",SecureRandom().nextInt(1000000000))
    db.runTransaction{tx->
     val numRef=db.collection("numbers").document(candidate)
     if(tx.get(numRef).exists())throw IllegalStateException("taken")
     tx.set(numRef,mapOf("uid" to uid))
     tx.set(db.collection("users").document(uid),mapOf("number" to candidate,"createdAt" to FieldValue.serverTimestamp()))
     candidate
    }.addOnSuccessListener{myNumber=it;onReady()}.addOnFailureListener{if(attempt<20)ensureNumber(attempt+1)else setStatus("تعذر إنشاء رقم، أعد فتح التطبيق")}
   }
  }.addOnFailureListener{setStatus("تعذر الاتصال بقاعدة البيانات")}
 }
 private fun onReady(){
  runOnUiThread{myNum.text=myNumber;setStatus("جاهز للاتصال")}
  listenIncoming();listenContacts()
 }
 private fun validNumber(n:String)=n.length==10&&n.all{it.isDigit()}
 private fun addContact(){
  val name=contactName.text.toString().trim();val num=contactNum.text.toString().trim()
  if(name.isEmpty()||!validNumber(num)){toast("أدخل الاسم ورقمًا صحيحًا من 10 أرقام");return}
  if(num==myNumber){toast("هذا رقمك");return}
  db.collection("numbers").document(num).get().addOnSuccessListener{
   if(!it.exists()){toast("لا يوجد مستخدم بهذا الرقم");return@addOnSuccessListener}
   db.collection("users").document(uid).collection("contacts").document(num).set(mapOf("name" to name,"number" to num))
    .addOnSuccessListener{toast("تمت إضافة "+name);contactName.text.clear();contactNum.text.clear()}
  }
 }
 private fun listenContacts(){
  db.collection("users").document(uid).collection("contacts").orderBy("name").addSnapshotListener{snap,_ ->
   if(snap==null)return@addSnapshotListener
   runOnUiThread{
    contactsBox.removeAllViews()
    if(snap.isEmpty)contactsBox.addView(label("لا يوجد أشخاص بعد. أضف شخصًا برقمه.",15f,gray))
    for(doc in snap.documents){
     val name=doc.getString("name")?:"";val num=doc.getString("number")?:doc.id
     val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;background=bg(Color.WHITE);setPadding(dp(14),dp(10),dp(14),dp(10))}
     val info=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
     info.addView(label(name,17f,dark,true))
     info.addView(label(num,14f,gray).apply{textDirection=View.TEXT_DIRECTION_LTR})
     row.addView(info,LinearLayout.LayoutParams(0,-2,1f))
     row.addView(btn("اتصال").apply{setOnClickListener{withMic{startCall(num)}}})
     contactsBox.addView(row,lp(8))
    }
   }
  }
 }
 private fun withMic(action:()->Unit){
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)action()
  else{pending=action;requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),1)}
 }
 override fun onRequestPermissionsResult(code:Int,perms:Array<out String>,res:IntArray){
  super.onRequestPermissionsResult(code,perms,res)
  if(res.isNotEmpty()&&res[0]==PackageManager.PERMISSION_GRANTED)pending?.invoke() else toast("يلزم إذن الميكروفون للمكالمات")
  pending=null
 }
 private fun ensureFactory(){
  if(factory!=null)return
  PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(this).createInitializationOptions())
  val adm=JavaAudioDeviceModule.builder(this)
   .setUseHardwareAcousticEchoCanceler(true)
   .setUseHardwareNoiseSuppressor(true)
   .setAudioSource(android.media.MediaRecorder.AudioSource.VOICE_COMMUNICATION)
   .createAudioDeviceModule()
  factory=PeerConnectionFactory.builder().setAudioDeviceModule(adm).createPeerConnectionFactory()
 }
 private fun audioConstraints()=MediaConstraints().apply{
  mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation","true"))
  mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression","true"))
  mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl","true"))
  mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter","true"))
  mandatory.add(MediaConstraints.KeyValuePair("googTypingNoiseDetection","true"))
 }
 private fun tuneSdp(sdp:String):String{
  return sdp.lines().joinToString("\r\n"){line->
   if(line.startsWith("a=fmtp:")&&line.contains("opus")){
    var l=line
    if(!l.contains("useinbandfec"))l+=";useinbandfec=1"
    if(!l.contains("maxaveragebitrate"))l+=";maxaveragebitrate=64000"
    if(!l.contains("stereo"))l+=";stereo=0;sprop-stereo=0"
    l
   }else line
  }
 }
 private fun setupPc(ref:DocumentReference,localSub:String){
  ensureFactory()
  val ice=listOf(
   PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
   PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer())
  val config=PeerConnection.RTCConfiguration(ice).apply{sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN;continualGatheringPolicy=PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY}
  pc=factory!!.createPeerConnection(config,object:PeerConnection.Observer{
   override fun onIceCandidate(c:IceCandidate){ref.collection(localSub).add(mapOf("sdpMid" to c.sdpMid,"sdpMLineIndex" to c.sdpMLineIndex,"candidate" to c.sdp))}
   override fun onConnectionChange(s:PeerConnection.PeerConnectionState){
    when(s){
     PeerConnection.PeerConnectionState.CONNECTED->setStatus("متصل — صوت واضح")
     PeerConnection.PeerConnectionState.DISCONNECTED,PeerConnection.PeerConnectionState.FAILED->setStatus("انقطع الاتصال")
     PeerConnection.PeerConnectionState.CLOSED->{}
     else->setStatus("جارٍ توصيل الصوت…")
    }
   }
   override fun onAddStream(stream:MediaStream){stream.audioTracks.forEach{it.setEnabled(true)}}
   override fun onTrack(r:RtpReceiver){(r.track()as? AudioTrack)?.setEnabled(true)}
   override fun onSignalingChange(s:PeerConnection.SignalingState){}
   override fun onIceConnectionChange(s:PeerConnection.IceConnectionState){}
   override fun onIceConnectionReceivingChange(r:Boolean){}
   override fun onIceGatheringChange(s:PeerConnection.IceGatheringState){}
   override fun onIceCandidatesRemoved(c:Array<out IceCandidate>){}
   override fun onRemoveStream(s:MediaStream){}
   override fun onDataChannel(d:DataChannel){}
   override fun onRenegotiationNeeded(){}
  })
  audioSource=factory!!.createAudioSource(audioConstraints())
  localTrack=factory!!.createAudioTrack("audio0",audioSource)
  localTrack?.setEnabled(true)
  pc?.addTrack(localTrack,listOf("stream0"))
  val am=getSystemService(Context.AUDIO_SERVICE)as AudioManager
  am.mode=AudioManager.MODE_IN_COMMUNICATION;am.isSpeakerphoneOn=speaker
 }
 private fun listenCandidates(ref:DocumentReference,sub:String){
  listeners.add(ref.collection(sub).addSnapshotListener{snap,_ ->
   snap?.documentChanges?.forEach{ch->
    if(ch.type==DocumentChange.Type.ADDED){
     val d=ch.document
     pc?.addIceCandidate(IceCandidate(d.getString("sdpMid"),d.getLong("sdpMLineIndex")?.toInt()?:0,d.getString("candidate")))
    }
   }
  })
 }
 private val sdpObserver get()=object:SdpObserver{
  override fun onCreateSuccess(d:SessionDescription){}
  override fun onSetSuccess(){}
  override fun onCreateFailure(e:String){setStatus("خطأ في إنشاء الاتصال")}
  override fun onSetFailure(e:String){setStatus("خطأ في إنشاء الاتصال")}
 }
 private fun showCallPanel(title:String,showAccept:Boolean){
  runOnUiThread{callTitle.text=title;acceptBtn.visibility=if(showAccept)View.VISIBLE else View.GONE;callPanel.visibility=View.VISIBLE}
 }
 private fun startCall(number:String){
  if(myNumber.isEmpty()){toast("انتظر إنشاء رقمك");return}
  if(!validNumber(number)){toast("أدخل رقمًا صحيحًا من 10 أرقام");return}
  if(number==myNumber){toast("لا يمكنك الاتصال برقمك");return}
  if(inCall){toast("أنت في مكالمة الآن");return}
  setStatus("جارٍ البحث عن الرقم…")
  db.collection("numbers").document(number).get().addOnSuccessListener{doc->
   val calleeUid=doc.getString("uid")
   if(calleeUid==null){setStatus("لا يوجد مستخدم بهذا الرقم");return@addOnSuccessListener}
   isCaller=true;inCall=true
   val ref=db.collection("calls").document();callRef=ref
   setupPc(ref,"callerCandidates")
   showCallPanel("اتصال بـ "+number,false);setStatus("جارٍ الاتصال…")
   pc?.createOffer(object:SdpObserver{
    override fun onCreateSuccess(offer:SessionDescription){
     val tuned=SessionDescription(offer.type,tuneSdp(offer.description))
     pc?.setLocalDescription(sdpObserver,tuned)
     ref.set(mapOf("callerUid" to uid,"callerNumber" to myNumber,"calleeUid" to calleeUid,"calleeNumber" to number,"offer" to mapOf("type" to "offer","sdp" to tuned.description),"status" to "ringing","createdAt" to FieldValue.serverTimestamp()))
    }
    override fun onSetSuccess(){}
    override fun onCreateFailure(e:String){setStatus("تعذر بدء المكالمة")}
    override fun onSetFailure(e:String){}
   },MediaConstraints().apply{mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio","true"))})
   listenCandidates(ref,"calleeCandidates")
   listeners.add(ref.addSnapshotListener{snap,_ ->
    if(snap==null||!snap.exists())return@addSnapshotListener
    when(snap.getString("status")){
     "accepted"->{
      val ans=snap.get("answer")as? Map<*,*>
      val sdp=ans?.get("sdp")as? String
      if(sdp!=null&&pc?.remoteDescription==null)pc?.setRemoteDescription(sdpObserver,SessionDescription(SessionDescription.Type.ANSWER,sdp))
      setStatus("جارٍ توصيل الصوت…")
     }
     "rejected"->{setStatus("تم رفض المكالمة");cleanup()}
     "ended"->{setStatus("انتهت المكالمة");cleanup()}
    }
   })
  }.addOnFailureListener{setStatus("تعذر الاتصال")}
 }
 private fun listenIncoming(){
  db.collection("calls").whereEqualTo("calleeUid",uid).whereEqualTo("status","ringing")
   .addSnapshotListener{snap,_ ->
    if(snap==null||snap.isEmpty||inCall)return@addSnapshotListener
    val doc=snap.documents.firstOrNull()?:return@addSnapshotListener
    incomingDoc=doc
    showCallPanel("مكالمة واردة من "+(doc.getString("callerNumber")?:""),true)
    setStatus("مكالمة واردة…")
    try{
     val uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
     ringtone=RingtoneManager.getRingtone(this,uri).apply{
      audioAttributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build();play()
     }
     (getSystemService(Context.VIBRATOR_SERVICE)as Vibrator).vibrate(VibrationEffect.createWaveform(longArrayOf(0,400,200,400),-1))
    }catch(e:Exception){}
   }
 }
 private fun acceptCall(){
  val doc=incomingDoc?:return
  withMic{
   stopRing();isCaller=false;inCall=true
   val ref=doc.reference;callRef=ref
   setupPc(ref,"calleeCandidates")
   showCallPanel("مكالمة مع "+(doc.getString("callerNumber")?:""),false)
   val offer=doc.get("offer")as? Map<*,*>
   val sdp=offer?.get("sdp")as? String
   if(sdp==null){setStatus("تعذر قبول المكالمة");cleanup();return@withMic}
   pc?.setRemoteDescription(sdpObserver,SessionDescription(SessionDescription.Type.OFFER,sdp))
   listenCandidates(ref,"callerCandidates")
   pc?.createAnswer(object:SdpObserver{
    override fun onCreateSuccess(answer:SessionDescription){
     val tuned=SessionDescription(answer.type,tuneSdp(answer.description))
     pc?.setLocalDescription(sdpObserver,tuned)
     ref.update(mapOf("answer" to mapOf("type" to "answer","sdp" to tuned.description),"status" to "accepted"))
    }
    override fun onSetSuccess(){}
    override fun onCreateFailure(e:String){setStatus("تعذر قبول المكالمة")}
    override fun onSetFailure(e:String){}
   },MediaConstraints())
   listeners.add(ref.addSnapshotListener{snap,_ ->
    if(snap?.getString("status")=="ended"){setStatus("انتهت المكالمة");cleanup()}
   })
  }
 }
 private fun stopRing(){try{ringtone?.stop()}catch(e:Exception){};ringtone=null}
 private fun toggleMute(b:Button){muted=!muted;localTrack?.setEnabled(!muted);b.text=if(muted)"إلغاء الكتم" else "كتم"}
 private fun toggleSpeaker(b:Button){
  speaker=!speaker
  val am=getSystemService(Context.AUDIO_SERVICE)as AudioManager;am.isSpeakerphoneOn=speaker
  b.text=if(speaker)"السماعة الداخلية" else "مكبر الصوت"
 }
 private fun endCall(notify:Boolean){
  stopRing()
  val ref=callRef;val doc=incomingDoc
  if(notify){
   if(!inCall&&doc!=null)doc.reference.update("status","rejected")
   else ref?.update("status","ended")
  }
  setStatus("انتهت المكالمة");cleanup()
 }
 private fun cleanup(){
  stopRing()
  listeners.forEach{it.remove()};listeners.clear()
  try{pc?.close()}catch(e:Exception){}
  pc=null;localTrack?.dispose();localTrack=null;audioSource?.dispose();audioSource=null
  callRef=null;incomingDoc=null;inCall=false;muted=false
  val am=getSystemService(Context.AUDIO_SERVICE)as AudioManager
  am.mode=AudioManager.MODE_NORMAL;am.isSpeakerphoneOn=false;speaker=false
  runOnUiThread{callPanel.visibility=View.GONE}
 }
 override fun onDestroy(){if(inCall)callRef?.update("status","ended");cleanup();super.onDestroy()}
}
'''
for path,content in F.items():
 d=os.path.dirname(path)
 if d:os.makedirs(d,exist_ok=True)
 open(path,'w',encoding='utf-8').write(content)
 print(path)
print('GEN_DONE')
