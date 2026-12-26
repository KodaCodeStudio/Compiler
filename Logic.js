var priority=["1.20.1","1.21.1","1.21.4","1.21.11","26.3","26.4.1"]
function javaRows(data){
    return data.versions.filter(v=>/^[a-zA-Z0-9][a-zA-Z0-9_ .+-]{0,80}$/.test(v.id))
    .map(v=>({id:v.id,type:v.type,mc:v.id,rank:priority.indexOf(v.id)}))
}
function horizonRows(data){
    return data.filter(v=>!v.draft && /^(v?[0-9][a-zA-Z0-9._-]*|nightly)$/.test(v.tag_name)
    && v.assets.some(a=>a.name==="horizon-windows-x64.zip" && a.state==="uploaded"))
    .map(v=>{
        let mc=(v.name+" "+v.body).match(/(?:Minecraft(?: Java Edition)?|Java Edition)\s+(\d+\.\d+(?:\.\d+)?)/i)
        return {id:v.tag_name,type:v.prerelease||v.tag_name==="nightly"?"preview":"stable",mc:mc?mc[1]:"unconfirmed",date:v.published_at}
    })
}
function filter(rows,h,all,query,type){
    let data=rows.slice()
    if(h)data.sort((a,b)=>a.date>b.date?-1:a.date<b.date?1:0)
    if(!all)return h?data.filter(v=>v.type==="stable").slice(0,1):data.filter(v=>v.rank>=0).sort((a,b)=>a.rank-b.rank)
    return data.filter(v=>(type==="all"||v.type===type)&&v.id.toLowerCase().includes(query.toLowerCase()))
}
function newer(tag){
    if(!/^v?\d+\.\d+\.\d+$/.test(tag))return false
    let a=tag.replace(/^v/,"").split(".").map(Number)
    return a[0]>0||a[1]>1||(a[1]===1&&a[2]>0)
}
function profileLabel(p){return p?(p.h?"Horizon · ":"Java · ")+p.id+" · "+p.loader+(p.build?" "+p.build:""):"Set up"}
function creation(p){
    let args=["instance","create",p.key]
    if(!p.h){
        args.push("--minecraft",p.id)
        if(p.loader!=="Vanilla"){
            args.push("--loader",p.loader.toLowerCase())
            if(p.build)args.push("--loader-version",p.build)
        }
        return [args]
    }
    return [["install",p.id],["prepare","--version",p.id,"--download"],args,["instance","version",p.key,p.id]]
}
function launch(p,account,ram,res,server){
    if(!p||!account||account.mode!==0||!/^[A-Za-z0-9_]{3,16}$/.test(account.name))return []
    let list=[],args=["play","--instance",p.key,"--account",account.name]
    if(p.h)args.push("--version",p.id)
    else list.push(["instance","java",p.key,"--auto","--memory",String(ram*1024),"--window",res])
    if(server)args.push("--server",server)
    return list.concat([args])
}
function searchRows(raw){
    let obj
    try{obj=JSON.parse(raw)}catch(e){return []}
    let rows=Array.isArray(obj)?obj:obj.results||obj.hits||obj.projects||obj.mods||obj.items
    if(!Array.isArray(rows))return []
    return rows.map(x=>({id:String(x.project_id||x.projectId||x.slug||x.id||""),
        title:String(x.title||x.name||x.slug||x.id||""),author:String(x.author||x.team||""),
        description:String(x.description||x.summary||""),version:String(x.version||"")}))
    .filter(x=>/^[a-zA-Z0-9][a-zA-Z0-9_.-]*$/.test(x.id))
}
function addresses(raw){
    let values=[]
    for(let part of raw.split(/[\s,]+/)){
        let m=part.match(/^([A-Za-z0-9][A-Za-z0-9.-]{0,252})(?::([0-9]{1,5}))?$/)
        if(!m)continue
        let port=Number(m[2]||25565)
        if(port>0&&port<65536)values.push([m[1],port])
    }
    return values.slice(0,32)
}
// Share a version recipe only. Never serialize the profile object.
function recipe(p){
    return JSON.stringify({schema:1,edition:p.h?"Horizon":"Java",version:p.id,loader:p.loader,build:p.build})
}
function parseRecipe(s,java,horizon){
    let p
    try{p=JSON.parse(s)}catch(e){return null}
    if(!p||p.schema!==1||!["Java","Horizon"].includes(p.edition)||typeof p.build!=="string")return null
    let h=p.edition==="Horizon"
    if(h?(p.loader!=="Rust"||p.build!==""):!["Vanilla","Fabric","Forge","NeoForge","Quilt"].includes(p.loader))return null
    if(p.build&&(p.loader==="Vanilla"||!/^[a-zA-Z0-9][a-zA-Z0-9._+-]{0,79}$/.test(p.build)))return null
    let row=(h?horizon:java).find(v=>v.id===p.version)
    if(!row||row.id==="nightly")return null
    return {h:h,id:row.id,mc:row.mc,name:row.id,loader:p.loader,build:p.build,ready:false}
}
function compatible(version,mc){
    if(!mc||mc==="unconfirmed")return false
    let tokens=version.split(/[^a-zA-Z0-9._]+/)
    return tokens.includes(mc)
}
