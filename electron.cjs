const {app,BrowserWindow}=require('electron');
const http=require('http'),fs=require('fs'),path=require('path');
const root=path.join(__dirname,'dist'),PORT=47831;
const types={'.html':'text/html','.js':'text/javascript','.mjs':'text/javascript','.json':'application/json','.wasm':'application/wasm'};
app.whenReady().then(()=>{
  http.createServer((q,r)=>{
    const f=path.join(root,path.normalize(decodeURIComponent(q.url.split('?')[0])));
    const file=f.endsWith(path.sep)?f+'index.html':f;
    fs.readFile(file,(e,d)=>{if(e){r.writeHead(404);return r.end();}
      r.writeHead(200,{'Content-Type':types[path.extname(file)]||'application/octet-stream'});r.end(d);});
  }).listen(PORT,'127.0.0.1',()=>{
    const w=new BrowserWindow({width:860,height:760,autoHideMenuBar:true,backgroundColor:'#0c0a1f'});
    w.loadURL(`http://127.0.0.1:${PORT}/`);
  });
});
app.on('window-all-closed',()=>app.quit());
