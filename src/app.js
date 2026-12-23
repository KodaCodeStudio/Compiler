import {FastTinyTTS} from '../.tiny/src/web/index.ts';

const $=s=>document.querySelector(s);
const voices={tiny:[['F2','Female'],['M2','Male']],hd:[['af_heart','Heart'],['af_bella','Bella'],['am_michael','Michael'],['bm_george','George']]};
let mode='tiny',busy=false,url=null,wave=[];
const engines={};

const sw=(async()=>{
  if(!('serviceWorker' in navigator))return;
  await navigator.serviceWorker.register('sw.js');
  await navigator.serviceWorker.ready;
  if(!navigator.serviceWorker.controller) await new Promise(r=>navigator.serviceWorker.addEventListener('controllerchange',r,{once:true}));
})();

function engine(k){
  return engines[k]??=(async()=>{
    await sw;
    if(k==='tiny') return FastTinyTTS.create({modelPath:'model/model.onnx',configPath:'model/config.json',phonemizerPath:'model/lexicon.tsv',wasmPath:'ort/',executionProviders:['wasm']});
    const {KokoroTTS}=await import('kokoro-js');
    return KokoroTTS.from_pretrained('onnx-community/Kokoro-82M-v1.0-ONNX',{dtype:'q8',device:'wasm',
      progress_callback:p=>p.file?.endsWith('.onnx')&&p.progress&&status(Math.round(p.progress)+'%')});
  })().catch(e=>{delete engines[k];throw e});
}

const status=t=>$('#status').textContent=t;
const split=t=>(t.match(/[^.!?\n]+[.!?]*/g)||[]).flatMap(s=>s.match(/.{1,200}(\s|$)|.{1,200}/g)||[]).map(s=>s.trim()).filter(Boolean);

function wav(parts){
  const n=parts.reduce((a,p)=>a+p.length,0),v=new DataView(new ArrayBuffer(44+n*2));
  const str=(o,s)=>[...s].forEach((c,i)=>v.setUint8(o+i,c.charCodeAt(0)));
  str(0,'RIFF');v.setUint32(4,36+n*2,true);str(8,'WAVEfmt ');v.setUint32(16,16,true);
  v.setUint16(20,1,true);v.setUint16(22,1,true);v.setUint32(24,24000,true);v.setUint32(28,48000,true);
  v.setUint16(32,2,true);v.setUint16(34,16,true);str(36,'data');v.setUint32(40,n*2,true);
  let o=44;for(const p of parts)for(const x of p){v.setInt16(o,Math.max(-1,Math.min(1,x))*32767,true);o+=2;}
  return new Blob([v],{type:'audio/wav'});
}

function draw(){
  const c=$('canvas'),g=c.getContext('2d'),w=c.width=c.clientWidth*devicePixelRatio,h=c.height=c.clientHeight*devicePixelRatio;
  const grad=g.createLinearGradient(0,0,w,0);grad.addColorStop(0,'#5ef2d6');grad.addColorStop(1,'#b18cff');
  g.fillStyle=grad;g.shadowColor='#7fd8ff';g.shadowBlur=14;
  const bars=72,step=w/bars;
  for(let i=0;i<bars;i++){
    let a=0;const s=Math.floor(i*wave.length/bars),e=Math.floor((i+1)*wave.length/bars);
    for(let j=s;j<e;j+=20)a=Math.max(a,Math.abs(wave[j]));
    const bh=Math.max(3*devicePixelRatio,a*h*.85);
    g.fillRect(i*step+step*.25,(h-bh)/2,step*.5,bh);
  }
}

function clear(){
  if(url)URL.revokeObjectURL(url);url=null;wave=[];
  $('audio').removeAttribute('src');$('#out').hidden=true;draw();
}

function setMode(k){
  mode=k;
  document.querySelectorAll('[data-mode]').forEach(b=>b.setAttribute('aria-pressed',b.dataset.mode===k));
  $('#voice').replaceChildren(...voices[k].map(([v,n])=>new Option(n,v)));
}

async function speak(){
  const parts=split($('textarea').value);
  if(!parts.length||busy)return;
  busy=true;$('#go').disabled=true;clear();status('Loading');
  try{
    const k=mode,voice=$('#voice').value,speed=+$('#speed').value,tts=await engine(k),audio=[];
    for(const [i,text] of parts.entries()){
      status(`${i+1}/${parts.length}`);
      await new Promise(r=>setTimeout(r));
      audio.push((k==='tiny'?await tts.synthesize({text,voice,speed}):await tts.generate(text,{voice,speed})).audio);
    }
    const blob=wav(audio);url=URL.createObjectURL(blob);
    wave=new Float32Array(await blob.slice(44).arrayBuffer().then(b=>Float32Array.from(new Int16Array(b),x=>x/32768)));
    $('audio').src=url;$('#dl').href=url;$('#out').hidden=false;draw();status('');
    $('audio').play().catch(()=>{});
  }catch(e){console.error(e);status('Failed. Check internet or RAM.');}
  busy=false;$('#go').disabled=false;
}

async function offline(){
  if(busy)return;
  busy=true;$('#off').disabled=$('#go').disabled=true;
  try{
    await sw;status('Saving');
    const c=await caches.open('offline');
    await c.addAll(await (await fetch('files.json')).json());
    await engine('tiny');
    if(confirm('Also save the HD voice? About 100 MB, 4 GB RAM recommended.')){
      const t=await engine('hd');
      for(const [voice] of voices.hd){status('Saving voices');await t.generate('Hi.',{voice});}
    }
    await navigator.storage?.persist?.();
    status('Ready offline');
  }catch(e){console.error(e);status('Offline save failed');}
  busy=false;$('#off').disabled=$('#go').disabled=false;
}

document.querySelectorAll('[data-mode]').forEach(b=>b.onclick=()=>setMode(b.dataset.mode));
$('#go').onclick=speak;$('#off').onclick=offline;
addEventListener('pagehide',()=>{clear();$('textarea').value='';status('');});
addEventListener('resize',draw);
setMode('tiny');draw();
