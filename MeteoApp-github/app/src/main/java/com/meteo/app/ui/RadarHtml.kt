package com.meteo.app.ui

/**
 * Radar pioggia in tempo reale con mappa Leaflet (nessun WebGL, funziona in qualsiasi WebView).
 * Dati radar: RainViewer (ultime 2 ore, ogni 10 minuti). Mappa: OpenStreetMap / CARTO.
 */
object RadarHtml {
    fun page(lat: Double, lon: Double): String = TEMPLATE
        .replace("__LAT__", lat.toString())
        .replace("__LON__", lon.toString())

    private const val TEMPLATE = """<!doctype html>
<html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
html,body{margin:0;height:100%;background:#1b2838;font-family:sans-serif}
#map{position:absolute;left:0;right:0;top:0;bottom:70px;background:#1b2838}
#bar{position:absolute;left:0;right:0;bottom:0;height:70px;background:#0c2a55;color:#fff;display:flex;align-items:center;padding:0 10px;box-sizing:border-box}
#play{width:44px;height:44px;border-radius:22px;border:0;background:#3d9bff;color:#fff;font-size:20px;flex:none}
#mid{flex:1;margin-left:12px;min-width:0}
#lbl{font-size:14px;font-weight:bold}
#sl{width:100%;margin:4px 0 0 0}
#leg{height:8px;border-radius:4px;margin-top:2px;background:linear-gradient(90deg,#9ad0ff,#3d86f0,#1f4fc8,#6a2fb5,#c2189a,#ff3b3b)}
#msg{position:absolute;top:8px;left:50px;right:8px;z-index:999;background:rgba(0,0,0,.65);color:#fff;font-size:12px;padding:6px 10px;border-radius:10px;display:none}
.leaflet-control-attribution{font-size:9px}
</style></head><body>
<div id="map"></div><div id="msg"></div>
<div id="bar"><button id="play">&#9208;</button>
<div id="mid"><div id="lbl">Carico il radar...</div><input id="sl" type="range" min="0" max="0" value="0"><div id="leg"></div></div></div>
<script>
var LAT=__LAT__, LON=__LON__;
var map=L.map('map',{zoomControl:true,attributionControl:true}).setView([LAT,LON],7);
L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png',{subdomains:'abcd',maxZoom:18,attribution:'&copy; OpenStreetMap &copy; CARTO | Radar: RainViewer'}).addTo(map);
L.circleMarker([LAT,LON],{radius:7,color:'#fff',weight:3,fillColor:'#f5a300',fillOpacity:1}).addTo(map);
var msg=document.getElementById('msg'),lbl=document.getElementById('lbl'),sl=document.getElementById('sl'),pb=document.getElementById('play');
function note(t){msg.textContent=t;msg.style.display=t?'block':'none';}
var layers=[],frames=[],cur=0,timer=null,playing=true;
function pad(n){return (n<10?'0':'')+n;}
function show(i){
  if(!frames.length)return;
  cur=(i+frames.length)%frames.length;
  for(var k=0;k<layers.length;k++){layers[k].setOpacity(k===cur?0.8:0);}
  var d=new Date(frames[cur].time*1000);
  var diff=Math.round((Date.now()-d.getTime())/60000);
  lbl.textContent=pad(d.getHours())+':'+pad(d.getMinutes())+(diff>0?' - '+diff+' min fa':' - adesso');
  sl.value=cur;
}
function tick(){
  if(!playing)return;
  var next=cur+1; var wait=next>=frames.length?1800:650;
  show(next);
  timer=setTimeout(tick,wait);
}
pb.onclick=function(){
  playing=!playing; pb.innerHTML=playing?'&#9208;':'&#9654;';
  clearTimeout(timer); if(playing)timer=setTimeout(tick,400);
};
sl.oninput=function(){playing=false;pb.innerHTML='&#9654;';clearTimeout(timer);show(parseInt(sl.value,10));};
fetch('https://api.rainviewer.com/public/weather-maps.json').then(function(r){return r.json();}).then(function(j){
  var host=j.host||'https://tilecache.rainviewer.com';
  frames=((j.radar&&j.radar.past)||[]).concat((j.radar&&j.radar.nowcast)||[]);
  if(!frames.length){note('Radar non disponibile in questo momento.');lbl.textContent='Nessun dato';return;}
  for(var i=0;i<frames.length;i++){
    var l=L.tileLayer(host+frames[i].path+'/256/{z}/{x}/{y}/2/1_1.png',{opacity:0,maxNativeZoom:7,maxZoom:18,zIndex:10+i});
    l.addTo(map); layers.push(l);
  }
  sl.max=frames.length-1; show(frames.length-1);
  timer=setTimeout(tick,1500);
}).catch(function(e){note('Impossibile caricare il radar. Controlla la connessione.');lbl.textContent='Errore di rete';});
</script></body></html>"""
}
