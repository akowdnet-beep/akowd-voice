package com.akowd.voice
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
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
fun normDigits(s:String):String{val b=StringBuilder();for(c in s){b.append(when(c){in '٠'..'٩'->('0'+(c-'٠'));in '۰'..'۹'->('0'+(c-'۰'));else->c})} ;return b.toString()}
fun onlyDigits(s:String)=normDigits(s).filter{it.isDigit()}
fun arabicDigits(s:String)=s.map{if(it.isDigit())('٠'+(it-'0')) else it}.joinToString("")
class MainActivity:Activity(){
 private val auth get()=FirebaseAuth.getInstance()
 private val db get()=FirebaseFirestore.getInstance()
 private val prefs get()=getSharedPreferences("akowd",Context.MODE_PRIVATE)
 private var uid="";private var myNumber="";private var myName="";private var myEmail="";private var hideName=false
 private lateinit var status:TextView;private lateinit var myNum:TextView;private lateinit var dial:EditText;private lateinit var peerName:TextView
 private lateinit var contactNum:EditText;private lateinit var contactsBox:LinearLayout;private lateinit var historyBox:LinearLayout
 private lateinit var accNum:TextView;private lateinit var accName:EditText;private lateinit var accEmail:EditText;private lateinit var hideSwitch:Switch
 private lateinit var callPanel:LinearLayout;private lateinit var callTitle:TextView;private lateinit var acceptBtn:Button;private lateinit var declineBtn:Button
 private lateinit var panels:List<View>;private lateinit var tabBtns:List<Button>
 private var factory:PeerConnectionFactory?=null;private var pc:PeerConnection?=null
 private var localTrack:AudioTrack?=null;private var audioSource:AudioSource?=null
 private var callRef:DocumentReference?=null;private var isCaller=false;private var inCall=false;private var answered=false
 private var callListener:ListenerRegistration?=null;private var candListener:ListenerRegistration?=null;private var incomingListener:ListenerRegistration?=null
 private var ringtone:Ringtone?=null;private var muted=false;private var speaker=false;private var guard=false;private var lastLookup="";private var peerUid="";private var peerDisplayName=""
 private val green=Color.parseColor("#0E7C5B");private val dark=Color.parseColor("#0B3D2E");private val bg=Color.parseColor("#F4F7F5")
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun bgc(c:Int,r:Int=16)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat()}
 private fun tv(t:String,s:Float=16f,c:Int=Color.BLACK,bold:Boolean=false)=TextView(this).apply{text=t;textSize=s;setTextColor(c);gravity=Gravity.CENTER;if(bold)typeface=Typeface.DEFAULT_BOLD;setPadding(dp(8),dp(6),dp(8),dp(6))}
 private fun btn(t:String,c:Int=green)=Button(this).apply{text=t;textSize=16f;setTextColor(Color.WHITE);background=bgc(c);isAllCaps=false;layoutParams=LinearLayout.LayoutParams(-1,dp(52)).apply{setMargins(dp(6),dp(5),dp(6),dp(5))}}
 private fun edit(h:String,phone:Boolean=false)=EditText(this).apply{hint=h;textSize=18f;gravity=Gravity.CENTER;background=bgc(Color.WHITE);setPadding(dp(14),dp(12),dp(14),dp(12));layoutParams=LinearLayout.LayoutParams(-1,dp(56)).apply{setMargins(dp(6),dp(5),dp(6),dp(5))};if(phone){inputType=InputType.TYPE_CLASS_PHONE;textDirection=View.TEXT_DIRECTION_LTR}}
 private fun col()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(16))}
 private fun scroll(v:View)=ScrollView(this).apply{setBackgroundColor(bg);addView(v);layoutParams=FrameLayout.LayoutParams(-1,-1)}
 private fun applySafeAreas(root:View){root.setOnApplyWindowInsetsListener{v,insets->if(android.os.Build.VERSION.SDK_INT>=30){val b=insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom)}else{v.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,insets.systemWindowInsetRight,insets.systemWindowInsetBottom)};insets};root.requestApplyInsets()};private fun toast(t:String)=Toast.makeText(this,t,Toast.LENGTH_LONG).show()
 override fun onCreate(b:Bundle?){
  super.onCreate(b)
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),1)
  val callCol=col()
  callCol.addView(tv("عكود",30f,dark,true));callCol.addView(tv("مكالمات صوتية عبر الإنترنت",14f,Color.GRAY))
  status=tv("جارٍ تسجيل الدخول…",15f,green);callCol.addView(status)
  myNum=tv("رقمي: —",18f,dark,true);myNum.textDirection=View.TEXT_DIRECTION_LTR;callCol.addView(myNum)
  callCol.addView(btn("نسخ رقمي").apply{setOnClickListener{val cm=getSystemService(Context.CLIPBOARD_SERVICE)as ClipboardManager;cm.setPrimaryClip(ClipData.newPlainText("number",myNumber));toast("تم نسخ رقمك: $myNumber")}})
  peerName=tv("",18f,green,true);callCol.addView(peerName)
  dial=edit("اكتب رقمًا من 10 أرقام",true);dial.textSize=26f;callCol.addView(dial)
  dial.addTextChangedListener(object:TextWatcher{
   override fun beforeTextChanged(s:CharSequence?,a:Int,b2:Int,c:Int){}
   override fun onTextChanged(s:CharSequence?,a:Int,b2:Int,c:Int){}
   override fun afterTextChanged(e:Editable?){
    if(guard)return;val raw=e?.toString()?:"";val n=normDigits(raw)
    if(n!=raw){guard=true;dial.setText(n);dial.setSelection(n.length);guard=false}
    val d=onlyDigits(n)
    if(d.length==10&&d!=lastLookup){lastLookup=d;peerName.text="جارٍ جلب الاسم من السحابة…";lookupNumber(d){u,name->if(onlyDigits(dial.text.toString())==d){peerUid=u?:"";peerDisplayName=name;peerName.text=when{u==null->"هذا الرقم غير موجود";name.isNotEmpty()->name;else->"رقم موجود (الاسم مخفي)"}}}}
    else if(d.length<10){lastLookup="";peerName.text="";peerUid="";peerDisplayName=""}
   }})
  val keys=listOf("1","2","3","4","5","6","7","8","9","*","0","#")
  for(r in 0..3){val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;layoutDirection=View.LAYOUT_DIRECTION_LTR}
   for(c in 0..2){val k=keys[r*3+c];row.addView(Button(this).apply{text=k;textSize=24f;setTextColor(dark);background=bgc(Color.WHITE,28);layoutParams=LinearLayout.LayoutParams(0,dp(62),1f).apply{setMargins(dp(5),dp(4),dp(5),dp(4))};setOnClickListener{val cur=dial.text.toString();if(onlyDigits(cur).length<10||k=="*"||k=="#")dial.setText(cur+k);dial.setSelection(dial.text.length)}})}
   callCol.addView(row)}
  val editRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;layoutDirection=View.LAYOUT_DIRECTION_LTR}
  editRow.addView(btn("مسح الكل",Color.GRAY).apply{layoutParams=LinearLayout.LayoutParams(0,dp(50),1f).apply{setMargins(dp(5),dp(4),dp(5),dp(4))};setOnClickListener{dial.setText("")}})
  editRow.addView(btn("⌫",Color.GRAY).apply{textSize=22f;layoutParams=LinearLayout.LayoutParams(0,dp(50),1f).apply{setMargins(dp(5),dp(4),dp(5),dp(4))};setOnClickListener{val t=dial.text.toString();if(t.isNotEmpty())dial.setText(t.dropLast(1))}})
  callCol.addView(editRow)
  callCol.addView(btn("📞 اتصال").apply{setOnClickListener{startCall()}})
  callPanel=col();callPanel.visibility=View.GONE;callPanel.background=bgc(Color.WHITE)
  callTitle=tv("",20f,dark,true);callPanel.addView(callTitle)
  acceptBtn=btn("قبول المكالمة");declineBtn=btn("إنهاء / رفض",Color.parseColor("#C62828"))
  acceptBtn.setOnClickListener{answerCall()};declineBtn.setOnClickListener{endCall(true)}
  callPanel.addView(acceptBtn);callPanel.addView(declineBtn)
  val ctrl=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
  ctrl.addView(btn("كتم",dark).apply{layoutParams=LinearLayout.LayoutParams(0,dp(50),1f);setOnClickListener{muted=!muted;localTrack?.setEnabled(!muted);text=if(muted)"إلغاء الكتم"else"كتم"}})
  ctrl.addView(btn("مكبر الصوت",dark).apply{layoutParams=LinearLayout.LayoutParams(0,dp(50),1f);setOnClickListener{speaker=!speaker;val am=getSystemService(Context.AUDIO_SERVICE)as AudioManager;am.isSpeakerphoneOn=speaker}})
  callPanel.addView(ctrl);callCol.addView(callPanel)
  callCol.addView(tv("سجل المكالمات",19f,dark,true))
  historyBox=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};callCol.addView(historyBox)
  val callPage=scroll(callCol)
  val contCol=col();contCol.addView(tv("جهات الاتصال",26f,dark,true))
  contCol.addView(tv("اكتب الرقم وسيُجلب الاسم تلقائيًا من السحابة عند الإضافة",13f,Color.GRAY))
  contactNum=edit("رقم جهة الاتصال (10 أرقام)",true);contCol.addView(contactNum)
  contCol.addView(btn("إضافة جهة اتصال").apply{setOnClickListener{addContact()}})
  contactsBox=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};contCol.addView(contactsBox)
  val contPage=scroll(contCol)
  val accCol=col();accCol.addView(tv("حسابي",26f,dark,true))
  accCol.addView(tv("رقمي",14f,Color.GRAY));accNum=tv("—",30f,dark,true);accNum.textDirection=View.TEXT_DIRECTION_LTR;accCol.addView(accNum)
  accCol.addView(tv("الاسم",14f,Color.GRAY));accName=edit("اسمك");accCol.addView(accName)
  accCol.addView(tv("البريد الإلكتروني",14f,Color.GRAY));accEmail=edit("example@mail.com");accEmail.inputType=InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;accEmail.textDirection=View.TEXT_DIRECTION_LTR;accCol.addView(accEmail)
  hideSwitch=Switch(this).apply{text="إخفاء اسمي";textSize=18f;setPadding(dp(8),dp(10),dp(8),dp(2))};accCol.addView(hideSwitch)
  accCol.addView(tv("عند تفعيل إخفاء الاسم لن يظهر اسمك للآخرين عند كتابة رقمك أو في جهات الاتصال، وسيظهر رقمك فقط. أوقف التفعيل في أي وقت ليظهر اسمك من جديد.",13f,Color.GRAY).apply{gravity=Gravity.START})
  accCol.addView(btn("حفظ بيانات الحساب").apply{setOnClickListener{saveAccount()}})
  val accPage=scroll(accCol)
  panels=listOf(contPage,callPage,accPage)
  val content=FrameLayout(this).apply{layoutParams=LinearLayout.LayoutParams(-1,0,1f);panels.forEach{addView(it)}}
  val bottom=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;layoutDirection=View.LAYOUT_DIRECTION_LTR;setBackgroundColor(Color.WHITE);setPadding(dp(4),dp(4),dp(4),dp(8))}
  val labels=listOf("👥\nجهات الاتصال","📞\nاتصال","👤\nحسابي")
  tabBtns=labels.mapIndexed{i,l->Button(this).apply{text=l;textSize=14f;isAllCaps=false;layoutParams=LinearLayout.LayoutParams(0,dp(64),1f).apply{setMargins(dp(3),0,dp(3),0)};setOnClickListener{showTab(i)}}}
  tabBtns.forEach{bottom.addView(it)}
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(bg);addView(content);addView(bottom)}
  applySafeAreas(root);setContentView(root);showTab(1);renderContacts();renderHistory();signIn()
 }
 private fun showTab(i:Int){panels.forEachIndexed{j,p->p.visibility=if(j==i)View.VISIBLE else View.GONE};tabBtns.forEachIndexed{j,b->b.background=bgc(if(j==i)green else Color.WHITE);b.setTextColor(if(j==i)Color.WHITE else dark)}}
 private fun signIn(){val u=auth.currentUser;if(u!=null){uid=u.uid;ensureNumber()}else auth.signInAnonymously().addOnSuccessListener{uid=it.user!!.uid;ensureNumber()}.addOnFailureListener{status.text="فشل تسجيل الدخول: ${it.message}"}}
 private fun ensureNumber(){db.collection("users").document(uid).get().addOnSuccessListener{doc->myName=doc.getString("name")?:"";myEmail=doc.getString("email")?:"";hideName=doc.getBoolean("hideName")?:false;val existing=onlyDigits(doc.getString("number")?:"");if(existing.length==10){myNumber=existing;publishProfile();ready()}else assignNumber(0)}.addOnFailureListener{status.text="خطأ في الاتصال بالسحابة: ${it.message}"}}
 private fun assignNumber(tries:Int){if(tries>20){status.text="تعذّر إنشاء رقم، حاول مجددًا";return};val candidate=String.format(Locale.US,"05%08d",SecureRandom().nextInt(100000000));db.collection("numbers").document(candidate).get().addOnSuccessListener{doc->val owner=doc.getString("uid");if(doc.exists()&&owner!=null&&owner!=uid)assignNumber(tries+1)else{myNumber=candidate;publishProfile();ready()}}.addOnFailureListener{assignNumber(tries+1)}}
 private fun publishProfile(){if(uid.isEmpty()||myNumber.isEmpty())return;db.collection("users").document(uid).set(mapOf("number" to myNumber,"name" to myName,"email" to myEmail,"hideName" to hideName,"updatedAt" to FieldValue.serverTimestamp()),SetOptions.merge());db.collection("numbers").document(myNumber).set(mapOf("uid" to uid,"number" to myNumber,"name" to if(hideName)"" else myName,"hideName" to hideName),SetOptions.merge())}
 private fun ready(){status.text="متصل — جاهز لاستقبال المكالمات";myNum.text="رقمي: $myNumber";accNum.text=myNumber;accName.setText(myName);accEmail.setText(myEmail);hideSwitch.isChecked=hideName;listenIncoming()}
 private fun saveAccount(){myName=accName.text.toString().trim();myEmail=accEmail.text.toString().trim();hideName=hideSwitch.isChecked;if(myEmail.isNotEmpty()&&!myEmail.contains("@")){toast("اكتب بريدًا إلكترونيًا صحيحًا");return};if(uid.isEmpty()){toast("انتظر اكتمال تسجيل الدخول");return};publishProfile();toast(if(hideName)"تم الحفظ — اسمك مخفي الآن" else "تم حفظ بيانات حسابك")}
 private fun lookupNumber(raw:String,cb:(String?,String)->Unit){val number=onlyDigits(raw);if(number.length!=10){cb(null,"");return};db.collection("numbers").document(number).get().addOnSuccessListener{doc->val u=doc.getString("uid");if(doc.exists()&&!u.isNullOrEmpty()){val hidden=doc.getBoolean("hideName")?:false;val n=doc.getString("name")?:"";if(hidden)cb(u,"")else if(n.isNotEmpty())cb(u,n)else db.collection("users").document(u).get().addOnSuccessListener{ud->cb(u,if(ud.getBoolean("hideName")==true)"" else ud.getString("name")?:"")}.addOnFailureListener{cb(u,"")}}else lookupInUsers(number,number,cb)}.addOnFailureListener{lookupInUsers(number,number,cb)}}
 private fun lookupInUsers(number:String,queryValue:String,cb:(String?,String)->Unit){db.collection("users").whereEqualTo("number",queryValue).limit(1).get().addOnSuccessListener{qs->val doc=qs.documents.firstOrNull();if(doc!=null){val u=doc.id;val hidden=doc.getBoolean("hideName")?:false;val n=if(hidden)"" else doc.getString("name")?:"";db.collection("users").document(u).set(mapOf("number" to number),SetOptions.merge());db.collection("numbers").document(number).set(mapOf("uid" to u,"number" to number,"name" to n,"hideName" to hidden),SetOptions.merge());cb(u,n)}else if(queryValue==number)lookupInUsers(number,arabicDigits(number),cb)else cb(null,"")}.addOnFailureListener{if(queryValue==number)lookupInUsers(number,arabicDigits(number),cb)else cb(null,"")}}
 private fun addContact(){val number=onlyDigits(contactNum.text.toString());if(number.length!=10){toast("اكتب رقمًا صحيحًا من 10 أرقام");return};toast("جارٍ جلب الاسم من السحابة…");lookupNumber(number){u,name->if(u==null){toast("هذا الرقم غير موجود");return@lookupNumber};val set=prefs.getStringSet("contacts",emptySet())!!.toMutableSet();set.removeAll{it.startsWith("$number|")};set.add("$number|${name.ifEmpty{"بدون اسم"}}");prefs.edit().putStringSet("contacts",set).apply();contactNum.setText("");renderContacts();toast("تمت إضافة ${name.ifEmpty{number}}")}}
 private fun renderContacts(){if(!::contactsBox.isInitialized)return;contactsBox.removeAllViews();val list=(prefs.getStringSet("contacts",emptySet())?:emptySet()).sorted();if(list.isEmpty()){contactsBox.addView(tv("لا توجد جهات اتصال بعد",15f,Color.GRAY));return};for(item in list){val p=item.split("|",limit=2);val number=p[0];val name=p.getOrElse(1){"بدون اسم"};val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;background=bgc(Color.WHITE);setPadding(dp(8),dp(6),dp(8),dp(6));layoutParams=LinearLayout.LayoutParams(-1,-2).apply{setMargins(0,dp(4),0,dp(4))}};row.addView(tv("$name\n$number",17f,dark).apply{gravity=Gravity.START;layoutParams=LinearLayout.LayoutParams(0,-2,1f)});row.addView(btn("📞").apply{layoutParams=LinearLayout.LayoutParams(dp(64),dp(50));setOnClickListener{showTab(1);dial.setText(number)}});row.addView(btn("حذف",Color.GRAY).apply{layoutParams=LinearLayout.LayoutParams(dp(72),dp(50));setOnClickListener{val s=prefs.getStringSet("contacts",emptySet())!!.toMutableSet();s.remove(item);prefs.edit().putStringSet("contacts",s).apply();renderContacts()}});contactsBox.addView(row)}}
 private fun addHistory(dir:String,number:String,name:String){val list=prefs.getString("history","")!!.split("\n").filter{it.isNotEmpty()}.toMutableList();list.add(0,"${System.currentTimeMillis()}|$dir|${onlyDigits(number)}|${name.replace("|"," ")}");prefs.edit().putString("history",list.take(50).joinToString("\n")).apply();renderHistory()}
 private fun renderHistory(){if(!::historyBox.isInitialized)return;historyBox.removeAllViews();val list=prefs.getString("history","")!!.split("\n").filter{it.isNotEmpty()};if(list.isEmpty()){historyBox.addView(tv("لا توجد مكالمات بعد",15f,Color.GRAY));return};val fmt=SimpleDateFormat("yyyy/MM/dd hh:mm a",Locale.US);for(item in list){val p=item.split("|");if(p.size<3)continue;val whenTxt=try{fmt.format(Date(p[0].toLong()))}catch(e:Exception){"".ifEmpty{""}};val title="${p[1]} ${p.getOrElse(3){""}} ${p[2]}".trim();historyBox.addView(tv("$title\n$whenTxt",15f,dark).apply{gravity=Gravity.START;background=bgc(Color.WHITE);layoutParams=LinearLayout.LayoutParams(-1,-2).apply{setMargins(0,dp(3),0,dp(3))};setOnClickListener{dial.setText(p[2])}})}}
 private fun initWebRTC(){if(factory!=null)return;PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(this).createInitializationOptions());val adm=JavaAudioDeviceModule.builder(this).setUseHardwareAcousticEchoCanceler(true).setUseHardwareNoiseSuppressor(true).createAudioDeviceModule();factory=PeerConnectionFactory.builder().setAudioDeviceModule(adm).createPeerConnectionFactory()}
 private fun newPeerConnection():PeerConnection{initWebRTC();val ice=listOf(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer());val conf=PeerConnection.RTCConfiguration(ice).apply{sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN};val p=factory!!.createPeerConnection(conf,object:PeerConnection.Observer{override fun onIceCandidate(c:IceCandidate){val col=if(isCaller)"callerCandidates" else "calleeCandidates";callRef?.collection(col)?.add(mapOf("sdpMid" to c.sdpMid,"sdpMLineIndex" to c.sdpMLineIndex,"candidate" to c.sdp))};override fun onConnectionChange(s:PeerConnection.PeerConnectionState){runOnUiThread{when(s){PeerConnection.PeerConnectionState.CONNECTED->{status.text="متصل بالمكالمة";callTitle.text="مكالمة جارية";stopRing()}PeerConnection.PeerConnectionState.DISCONNECTED,PeerConnection.PeerConnectionState.FAILED,PeerConnection.PeerConnectionState.CLOSED->{if(inCall){toast("انتهت المكالمة");endCall(false)}}else->{}}}};override fun onSignalingChange(s:PeerConnection.SignalingState){};override fun onIceConnectionChange(s:PeerConnection.IceConnectionState){};override fun onIceConnectionReceivingChange(b:Boolean){};override fun onIceGatheringChange(s:PeerConnection.IceGatheringState){};override fun onIceCandidatesRemoved(a:Array<out IceCandidate>?){};override fun onAddStream(s:MediaStream?){};override fun onRemoveStream(s:MediaStream?){};override fun onDataChannel(d:DataChannel?){};override fun onRenegotiationNeeded(){};override fun onAddTrack(r:RtpReceiver?,streams:Array<out MediaStream>?){}})!!;audioSource=factory!!.createAudioSource(MediaConstraints());localTrack=factory!!.createAudioTrack("audio0",audioSource);localTrack!!.setEnabled(!muted);p.addTrack(localTrack,listOf("stream0"));pc=p;return p}
 private fun setAudioMode(){val am=getSystemService(Context.AUDIO_SERVICE)as AudioManager;am.mode=AudioManager.MODE_IN_COMMUNICATION;am.isSpeakerphoneOn=speaker}
 private fun startCall(){val number=onlyDigits(dial.text.toString());if(uid.isEmpty()||myNumber.isEmpty()){toast("انتظر اكتمال تسجيل الدخول");return};if(number.length!=10){toast("اكتب رقمًا صحيحًا من 10 أرقام");return};if(number==myNumber){toast("لا يمكنك الاتصال برقمك");return};status.text="جارٍ البحث عن الرقم $number…";lookupNumber(number){targetUid,name->if(targetUid==null){status.text="هذا الرقم غير موجود";toast("هذا الرقم غير موجود — تأكد أن الطرف الآخر فتح التطبيق وسجّل رقمه");return@lookupNumber};peerDisplayName=name;addHistory("صادرة",number,name);isCaller=true;inCall=true;answered=false;setAudioMode();callRef=db.collection("calls").document();val p=newPeerConnection();p.createOffer(object:SdpObserver{override fun onCreateSuccess(desc:SessionDescription){p.setLocalDescription(SimpleSdpObserver(),desc);callRef!!.set(mapOf("callerUid" to uid,"calleeUid" to targetUid,"fromNumber" to myNumber,"toNumber" to number,"fromName" to if(hideName)"" else myName,"status" to "ringing","offer" to mapOf("type" to desc.type.canonicalForm(),"sdp" to desc.description),"createdAt" to FieldValue.serverTimestamp()));showCallUi("جارٍ الاتصال بـ ${name.ifEmpty{number}}…",false);status.text="جارٍ الاتصال…";listenCallDoc();listenCandidates("calleeCandidates")};override fun onCreateFailure(e:String?){runOnUiThread{status.text="فشل إنشاء المكالمة: $e";endCall(false)}};override fun onSetSuccess(){};override fun onSetFailure(e:String?){}},MediaConstraints().apply{mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio","true"))})}}
 private fun listenIncoming(){incomingListener?.remove();incomingListener=db.collection("calls").whereEqualTo("calleeUid",uid).whereEqualTo("status","ringing").addSnapshotListener{snap,err->if(err!=null||snap==null)return@addSnapshotListener;for(change in snap.documentChanges){if(change.type==DocumentChange.Type.ADDED&&!inCall){val doc=change.document;val created=doc.getTimestamp("createdAt")?.toDate()?.time?:0L;if(created>0&&System.currentTimeMillis()-created>60000)continue;callRef=doc.reference;isCaller=false;inCall=true;answered=false;val from=onlyDigits(doc.getString("fromNumber")?:"");val fromName=doc.getString("fromName")?:"";addHistory("واردة",from,fromName);showCallUi("مكالمة واردة من ${fromName.ifEmpty{from}}",true);status.text="مكالمة واردة";if(fromName.isEmpty()&&from.length==10)lookupNumber(from){_,n->if(n.isNotEmpty())callTitle.text="مكالمة واردة من $n"};startRing();listenCallDoc()}}}}
 private fun answerCall(){val ref=callRef?:return;stopRing();setAudioMode();acceptBtn.visibility=View.GONE;ref.get().addOnSuccessListener{doc->val offer=doc.get("offer")as?Map<*,*>?:return@addOnSuccessListener;val p=newPeerConnection();p.setRemoteDescription(SimpleSdpObserver(),SessionDescription(SessionDescription.Type.fromCanonicalForm(offer["type"]as String),offer["sdp"]as String));p.createAnswer(object:SdpObserver{override fun onCreateSuccess(desc:SessionDescription){p.setLocalDescription(SimpleSdpObserver(),desc);answered=true;ref.update(mapOf("answer" to mapOf("type" to desc.type.canonicalForm(),"sdp" to desc.description),"status" to "answered"));callTitle.text="مكالمة جارية";listenCandidates("callerCandidates")};override fun onCreateFailure(e:String?){runOnUiThread{toast("فشل قبول المكالمة: $e");endCall(true)}};override fun onSetSuccess(){};override fun onSetFailure(e:String?){}},MediaConstraints())}}
 private fun listenCallDoc(){callListener?.remove();callListener=callRef?.addSnapshotListener{snap,err->if(err!=null||snap==null||!snap.exists())return@addSnapshotListener;val st=snap.getString("status");if(isCaller&&!answered){val ans=snap.get("answer")as?Map<*,*>;if(ans!=null){answered=true;pc?.setRemoteDescription(SimpleSdpObserver(),SessionDescription(SessionDescription.Type.fromCanonicalForm(ans["type"]as String),ans["sdp"]as String));status.text="تم الرد — جارٍ توصيل الصوت…"}};if(st=="ended"||st=="declined"){if(inCall){toast(if(st=="declined")"تم رفض المكالمة" else "انتهت المكالمة");endCall(false)}}}}
 private fun listenCandidates(col:String){candListener?.remove();candListener=callRef?.collection(col)?.addSnapshotListener{snap,err->if(err!=null||snap==null)return@addSnapshotListener;for(change in snap.documentChanges){if(change.type==DocumentChange.Type.ADDED){val d=change.document;pc?.addIceCandidate(IceCandidate(d.getString("sdpMid"),(d.getLong("sdpMLineIndex")?:0L).toInt(),d.getString("candidate")))}}}}
 private fun showCallUi(title:String,incoming:Boolean){showTab(1);callPanel.visibility=View.VISIBLE;callTitle.text=title;acceptBtn.visibility=if(incoming)View.VISIBLE else View.GONE}
 private fun endCall(notify:Boolean){stopRing();if(notify)callRef?.update("status",if(!isCaller&&!answered)"declined" else "ended");callListener?.remove();candListener?.remove();callListener=null;candListener=null;pc?.close();pc=null;localTrack?.dispose();localTrack=null;audioSource?.dispose();audioSource=null;callRef=null;inCall=false;answered=false;muted=false;val am=getSystemService(Context.AUDIO_SERVICE)as AudioManager;am.mode=AudioManager.MODE_NORMAL;am.isSpeakerphoneOn=false;speaker=false;callPanel.visibility=View.GONE;status.text="متصل — جاهز لاستقبال المكالمات"}
 private fun startRing(){try{val uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);ringtone=RingtoneManager.getRingtone(this,uri);ringtone?.audioAttributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();ringtone?.play()}catch(e:Exception){};try{(getSystemService(Context.VIBRATOR_SERVICE)as Vibrator).vibrate(VibrationEffect.createWaveform(longArrayOf(0,500,300,500),0))}catch(e:Exception){}}
 private fun stopRing(){try{ringtone?.stop()}catch(e:Exception){};ringtone=null;try{(getSystemService(Context.VIBRATOR_SERVICE)as Vibrator).cancel()}catch(e:Exception){}}
 override fun onDestroy(){endCall(true);incomingListener?.remove();super.onDestroy()}
 class SimpleSdpObserver:SdpObserver{override fun onCreateSuccess(d:SessionDescription?){};override fun onCreateFailure(e:String?){};override fun onSetSuccess(){};override fun onSetFailure(e:String?){}}
}
