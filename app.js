'use strict';
// عكود للويب: نفس مخطط Firestore في تطبيق أندرويد (numbers/profiles/calls)
const firebaseConfig={apiKey:'AIzaSyADJcQXzUOIcThNrvrlliFgDQY1cbZ_EPA',authDomain:'akowd-voice.firebaseapp.com',projectId:'akowd-voice',storageBucket:'akowd-voice.firebasestorage.app',messagingSenderId:'420980606910',appId:'1:420980606910:web:akowd-voice-web'};
firebase.initializeApp(firebaseConfig);
const auth=firebase.auth(),db=firebase.firestore();
const $=id=>document.getElementById(id);
const ICE={iceServers:[{urls:'stun:stun.l.google.com:19302'},{urls:'stun:stun1.l.google.com:19302'}]};
let uid=null,myNumber=localStorage.getItem('akowd_number')||'',myName=localStorage.getItem('akowd_name')||'';
let pc=null,localStream=null,callRef=null,unsubs=[],pendingCandidates=[],remoteSet=false;
let callState=null,peerNumber='',peerName='',callStartedAt=0,timerInt=null,ringInt=null,audioCtx=null,incomingId=null,historySaved=true,ringTimeout=null;
function toast(m){const t=$('toast');t.textContent=m;t.classList.remove('hidden');setTimeout(()=>t.classList.add('hidden'),3200);}
function setStatus(m){$('connStatus').textContent=m;}
function esc(s){return String(s||'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
function validNumber(n){return /^05\d{8}$/.test(n);}
function contactNameFor(n){const c=load('akowd_contacts').find(x=>x.number===n);return c?c.name:'';}
function load(k){try{return JSON.parse(localStorage.getItem(k)||'[]');}catch(e){return[];}}
function save(k,v){localStorage.setItem(k,JSON.stringify(v));}
// التبويبات ولوحة الاتصال
document.querySelectorAll('#tabs button').forEach(b=>b.onclick=()=>{document.querySelectorAll('#tabs button').forEach(x=>x.classList.toggle('active',x===b));document.querySelectorAll('.panel').forEach(p=>p.classList.toggle('active',p.id==='tab-'+b.dataset.tab));});
'123456789*0#'.split('').forEach(d=>{const b=document.createElement('button');b.textContent=d;b.onclick=()=>{if($('dialInput').value.length<10){$('dialInput').value+=d;onDialInput();}};$('pad').appendChild(b);});
$('backBtn').onclick=()=>{$('dialInput').value=$('dialInput').value.slice(0,-1);onDialInput();};
$('dialInput').addEventListener('input',e=>{e.target.value=e.target.value.replace(/\D/g,'').slice(0,10);onDialInput();});
let lookupTimer=null;
function onDialInput(){const n=$('dialInput').value;$('dialName').textContent=contactNameFor(n)||'';clearTimeout(lookupTimer);if(validNumber(n)&&!contactNameFor(n))lookupTimer=setTimeout(async()=>{const p=await lookupNumber(n);if(p&&p.name&&$('dialInput').value===n)$('dialName').textContent=p.name;},500);}
async function lookupNumber(n){try{const s=await db.collection('numbers').doc(n).get();if(!s.exists)return null;const owner=s.data().uid;const pr=await db.collection('profiles').doc(owner).get();return{uid:owner,name:pr.exists?(pr.data().name||''):''};}catch(e){return null;}}
// جهات الاتصال والسجل (محليًا كما في أندرويد)
function renderContacts(){const list=load('akowd_contacts');$('contactsList').innerHTML=list.length?list.map((c,i)=>'<div class="item"><div class="info"><div class="name">'+esc(c.name)+'</div><div class="sub" dir="ltr">'+esc(c.number)+'</div></div><button data-call="'+i+'">📞</button><button class="del" data-del="'+i+'">🗑</button></div>').join(''):'<div class="empty">لا توجد جهات اتصال بعد</div>';document.querySelectorAll('[data-call]').forEach(b=>b.onclick=()=>{$('dialInput').value=list[+b.dataset.call].number;onDialInput();startCall(list[+b.dataset.call].number);});document.querySelectorAll('[data-del]').forEach(b=>b.onclick=()=>{list.splice(+b.dataset.del,1);save('akowd_contacts',list);renderContacts();toast('حُذفت جهة الاتصال');});}
function addContact(name,number){if(!name)return toast('أدخل الاسم');if(!validNumber(number))return toast('الرقم يجب أن يكون 10 أرقام ويبدأ بـ 05');const list=load('akowd_contacts').filter(c=>c.number!==number);list.unshift({name,number});save('akowd_contacts',list);renderContacts();toast('حُفظت جهة الاتصال');}
$('addContactBtn').onclick=()=>{addContact($('contactName').value.trim(),$('contactNumber').value.trim());$('contactName').value='';$('contactNumber').value='';};
$('saveContactBtn').onclick=()=>{const n=$('dialInput').value;if(!validNumber(n))return toast('أدخل رقمًا صحيحًا أولًا');const name=prompt('اسم جهة الاتصال',contactNameFor(n)||$('dialName').textContent||'');if(name)addContact(name.trim(),n);};
function addHistory(number,name,direction,durationSec){const h=load('akowd_history');h.unshift({number,name:name||contactNameFor(number),direction,duration:durationSec,at:Date.now()});save('akowd_history',h.slice(0,100));renderHistory();}
function renderHistory(){const h=load('akowd_history');$('historyList').innerHTML=h.length?h.map(x=>{const icon=x.direction==='outgoing'?'↗️':(x.duration>0?'↙️':'📵');const label=x.direction==='outgoing'?'صادرة':(x.duration>0?'واردة':'فائتة');const when=new Date(x.at).toLocaleString('ar');const dur=x.duration?(' • '+fmt(x.duration)):'';return '<div class="item"><div class="info"><div class="name">'+icon+' '+esc(x.name||x.number)+'</div><div class="sub"><span dir="ltr">'+esc(x.number)+'</span> • '+label+dur+'<br>'+esc(when)+'</div></div><button data-hcall="'+esc(x.number)+'">📞</button></div>';}).join(''):'<div class="empty">لا توجد مكالمات بعد</div>';document.querySelectorAll('[data-hcall]').forEach(b=>b.onclick=()=>{$('dialInput').value=b.dataset.hcall;onDialInput();startCall(b.dataset.hcall);});}
$('clearHistoryBtn').onclick=()=>{save('akowd_history',[]);renderHistory();};
function fmt(s){return String(Math.floor(s/60)).padStart(2,'0')+':'+String(s%60).padStart(2,'0');}
// الحساب
function showMyNumber(){$('myNumber').textContent=myNumber||'جارٍ التجهيز…';$('accNumber').textContent=myNumber||'—';$('accName').value=myName;}
$('copyBtn').onclick=async()=>{if(myNumber){await navigator.clipboard.writeText(myNumber).catch(()=>{});toast('نُسخ رقمك: '+myNumber);}};
$('shareBtn').onclick=async()=>{const text='رقمي في عكود: '+myNumber+' — اتصل بي من '+location.href;if(navigator.share)await navigator.share({title:'عكود',text,url:location.href}).catch(()=>{});else{await navigator.clipboard.writeText(text).catch(()=>{});toast('نُسخت بيانات المشاركة');}};
$('saveNameBtn').onclick=async()=>{myName=$('accName').value.trim();localStorage.setItem('akowd_name',myName);await publishProfile();toast('حُفظ الاسم');};
async function publishProfile(){if(uid&&myNumber)await db.collection('profiles').doc(uid).set({number:myNumber,name:myName,updatedAt:firebase.firestore.FieldValue.serverTimestamp()},{merge:true});}
async function ensureNumber(){if(myNumber&&validNumber(myNumber)){const s=await db.collection('numbers').doc(myNumber).get();if(s.exists&&s.data().uid===uid)return;if(!s.exists){await db.collection('numbers').doc(myNumber).set({uid,createdAt:firebase.firestore.FieldValue.serverTimestamp()});return;}}
for(let i=0;i<30;i++){const cand='05'+String(Math.floor(10000000+Math.random()*90000000));try{await db.runTransaction(async tx=>{const ref=db.collection('numbers').doc(cand);const s=await tx.get(ref);if(s.exists)throw new Error('taken');tx.set(ref,{uid,createdAt:firebase.firestore.FieldValue.serverTimestamp()});});myNumber=cand;localStorage.setItem('akowd_number',myNumber);return;}catch(e){if(e.message!=='taken'&&i>5)throw e;}}
throw new Error('تعذر تخصيص رقم');}
// الصوت والرنين
async function getMic(){if(localStream)return localStream;localStream=await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:true,noiseSuppression:true},video:false});return localStream;}
function beep(freq,dur){try{audioCtx=audioCtx||new(window.AudioContext||window.webkitAudioContext)();const o=audioCtx.createOscillator(),g=audioCtx.createGain();o.frequency.value=freq;g.gain.value=0.08;o.connect(g);g.connect(audioCtx.destination);o.start();o.stop(audioCtx.currentTime+dur);}catch(e){}}
function startRing(incoming){stopRing();const ring=()=>{beep(incoming?880:440,0.4);if(incoming&&navigator.vibrate)navigator.vibrate(400);};ring();ringInt=setInterval(ring,2000);}
function stopRing(){if(ringInt)clearInterval(ringInt);ringInt=null;if(navigator.vibrate)navigator.vibrate(0);}
// واجهة المكالمة
function showCall(label,status,incoming){$('peerLabel').textContent=label;$('callStatus').textContent=status;$('callTimer').textContent='00:00';$('answerBtn').classList.toggle('hidden',!incoming);$('hangupLabel').textContent=incoming?'رفض':'إنهاء';$('muteBtn').classList.remove('on');$('speakerBtn').classList.remove('on');$('callOverlay').classList.remove('hidden');}
function startTimer(){callStartedAt=Date.now();clearInterval(timerInt);timerInt=setInterval(()=>{$('callTimer').textContent=fmt(Math.floor((Date.now()-callStartedAt)/1000));},500);}
function durationSec(){return callStartedAt?Math.floor((Date.now()-callStartedAt)/1000):0;}
function newPeer(candidateCollection){pc=new RTCPeerConnection(ICE);remoteSet=false;pendingCandidates=[];localStream.getTracks().forEach(t=>pc.addTrack(t,localStream));pc.ontrack=e=>{$('remoteAudio').srcObject=e.streams[0];$('remoteAudio').play().catch(()=>{});};pc.onicecandidate=e=>{if(e.candidate&&callRef)callRef.collection(candidateCollection).add(e.candidate.toJSON()).catch(()=>{});};pc.onconnectionstatechange=()=>{if(!pc)return;if(pc.connectionState==='connected'){$('callStatus').textContent='متصل';stopRing();if(!callStartedAt)startTimer();}if(['failed','disconnected','closed'].includes(pc.connectionState)&&callState==='active')setTimeout(()=>{if(pc&&['failed','closed'].includes(pc.connectionState))finishCall('انقطع الاتصال',true);},3000);};return pc;}
async function addRemoteCandidate(data){try{const c=new RTCIceCandidate(data);if(remoteSet&&pc)await pc.addIceCandidate(c);else pendingCandidates.push(c);}catch(e){}}
async function flushCandidates(){remoteSet=true;for(const c of pendingCandidates){try{await pc.addIceCandidate(c);}catch(e){}}pendingCandidates=[];}
function listenCandidates(name){unsubs.push(callRef.collection(name).onSnapshot(s=>{s.docChanges().forEach(ch=>{if(ch.type==='added')addRemoteCandidate(ch.doc.data());});}));}
async function startCall(number){if(callState)return;if(!uid||!myNumber)return toast('جارٍ تجهيز الحساب، حاول بعد لحظات');if(!validNumber(number))return toast('أدخل رقم عكود صحيحًا من 10 أرقام يبدأ بـ 05');if(number===myNumber)return toast('لا يمكنك الاتصال برقمك');
try{setStatus('جارٍ البحث عن الرقم…');const target=await lookupNumber(number);if(!target)return toast('هذا الرقم غير مسجل في عكود');await getMic();peerNumber=number;peerName=contactNameFor(number)||target.name||'';callState='outgoing';historySaved=false;callStartedAt=0;showCall(peerName||number,'جارٍ الاتصال…',false);startRing(false);
callRef=db.collection('calls').doc();newPeer('callerCandidates');listenCandidates('calleeCandidates');
const offer=await pc.createOffer();await pc.setLocalDescription(offer);
await callRef.set({callerUid:uid,calleeUid:target.uid,callerNumber:myNumber,calleeNumber:number,callerName:myName,status:'ringing',offer:{type:offer.type,sdp:offer.sdp},createdAt:firebase.firestore.FieldValue.serverTimestamp()});
setStatus('متصل — رقمك '+myNumber);
ringTimeout=setTimeout(()=>{if(callState==='outgoing')finishCall('لا يوجد رد',true);},60000);
unsubs.push(callRef.onSnapshot(async s=>{if(!s.exists)return;const d=s.data();if(d.answer&&pc&&!pc.currentRemoteDescription){await pc.setRemoteDescription(new RTCSessionDescription(d.answer));await flushCandidates();}if(d.status==='accepted'){$('callStatus').textContent='متصل';stopRing();clearTimeout(ringTimeout);if(!callStartedAt)startTimer();}if(d.status==='rejected')finishCall('رُفضت المكالمة',false);if(d.status==='ended'&&callState)finishCall('انتهت المكالمة',false);}));
}catch(e){console.error(e);toast(e.name==='NotAllowedError'?'اسمح باستخدام الميكروفون لإجراء المكالمة':'تعذر بدء المكالمة: '+e.message);cleanup();}}
$('callBtn').onclick=()=>startCall($('dialInput').value.trim());
function listenIncoming(){db.collection('calls').where('calleeUid','==',uid).onSnapshot(s=>{s.docChanges().forEach(ch=>{const d=ch.doc.data();if(ch.type==='added'&&d.status==='ringing'&&!callState){const created=d.createdAt?d.createdAt.toMillis():Date.now();if(Date.now()-created>120000)return;incomingId=ch.doc.id;peerNumber=d.callerNumber||'';peerName=contactNameFor(peerNumber)||d.callerName||'';callState='incoming';historySaved=false;callStartedAt=0;showCall(peerName||peerNumber,'مكالمة واردة…',true);startRing(true);if(Notification&&Notification.permission==='granted')new Notification('عكود',{body:'مكالمة واردة من '+(peerName||peerNumber)});}
if(ch.type==='modified'&&incomingId===ch.doc.id&&d.status==='ended'&&callState==='incoming')finishCall('فائتة',false);});},e=>console.error(e));}
$('answerBtn').onclick=async()=>{if(callState!=='incoming'||!incomingId)return;try{await getMic();callRef=db.collection('calls').doc(incomingId);const s=await callRef.get();if(!s.exists||s.data().status!=='ringing')return finishCall('انتهت المكالمة',false);newPeer('calleeCandidates');listenCandidates('callerCandidates');await pc.setRemoteDescription(new RTCSessionDescription(s.data().offer));await flushCandidates();const answer=await pc.createAnswer();await pc.setLocalDescription(answer);await callRef.update({answer:{type:answer.type,sdp:answer.sdp},status:'accepted'});callState='active';stopRing();$('answerBtn').classList.add('hidden');$('hangupLabel').textContent='إنهاء';$('callStatus').textContent='متصل';startTimer();
unsubs.push(callRef.onSnapshot(snap=>{if(snap.exists&&snap.data().status==='ended'&&callState)finishCall('انتهت المكالمة',false);}));}catch(e){console.error(e);toast(e.name==='NotAllowedError'?'اسمح باستخدام الميكروفون للرد':'تعذر الرد: '+e.message);}};
$('hangupBtn').onclick=()=>{if(callState==='incoming'&&incomingId){db.collection('calls').doc(incomingId).update({status:'rejected'}).catch(()=>{});finishCall('رُفضت المكالمة',false);}else finishCall('انتهت المكالمة',true);};
async function finishCall(message,notifyRemote){if(!callState&&!callRef)return;const wasIncoming=callState==='incoming'||(callState==='active'&&incomingId);const dur=durationSec();if(!historySaved&&peerNumber){addHistory(peerNumber,peerName,wasIncoming?'incoming':'outgoing',dur);historySaved=true;}if(notifyRemote&&callRef)await callRef.update({status:'ended'}).catch(()=>{});toast(message);cleanup();}
function cleanup(){stopRing();clearTimeout(ringTimeout);clearInterval(timerInt);unsubs.forEach(u=>{try{u();}catch(e){}});unsubs=[];if(pc){pc.close();pc=null;}if(localStream){localStream.getTracks().forEach(t=>t.stop());localStream=null;}$('remoteAudio').srcObject=null;$('callOverlay').classList.add('hidden');callRef=null;callState=null;incomingId=null;peerNumber='';peerName='';callStartedAt=0;}
$('muteBtn').onclick=()=>{if(!localStream)return;const t=localStream.getAudioTracks()[0];t.enabled=!t.enabled;$('muteBtn').classList.toggle('on',!t.enabled);toast(t.enabled?'الميكروفون يعمل':'كُتم الميكروفون');};
$('speakerBtn').onclick=()=>{const a=$('remoteAudio');const on=a.volume<1;a.volume=on?1:0.4;$('speakerBtn').classList.toggle('on',on);toast(on?'السماعة الخارجية':'سماعة الأذن');};
window.addEventListener('beforeunload',()=>{if(callRef&&callState)callRef.update({status:'ended'}).catch(()=>{});});
// بدء التشغيل: تسجيل مجهول + رقم ثابت لهذا المتصفح
renderContacts();renderHistory();showMyNumber();
auth.onAuthStateChanged(async user=>{if(!user){try{await auth.signInAnonymously();}catch(e){setStatus('تعذر تسجيل الدخول: '+e.message);toast('فعّل تسجيل الدخول المجهول في Firebase');}return;}
uid=user.uid;try{await ensureNumber();await publishProfile();showMyNumber();setStatus('متصل — رقمك '+myNumber+' • جاهز لاستقبال المكالمات');listenIncoming();if(Notification&&Notification.permission==='default')Notification.requestPermission().catch(()=>{});}catch(e){console.error(e);setStatus('حدث خطأ: '+e.message);toast('تعذر تجهيز الرقم: '+e.message);}});
