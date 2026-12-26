const fs=require("fs"),vm=require("vm"),assert=require("node:assert/strict")
const l={}
vm.runInNewContext(fs.readFileSync("Logic.js","utf8"),l)
let j=l.javaRows({versions:["1.21.4","1.20.1","new","26.4.1","--bad"].map(id=>({id,type:"release"}))})
assert.equal(l.filter(j,false,false).map(v=>v.id).join(),"1.20.1,1.21.4,26.4.1")
assert.equal(l.filter(j,false,true,"new","release").length,1)
let h=l.horizonRows(["v1","v2","nightly","launcher@3","v4"].map((tag_name,i)=>({tag_name,published_at:String(i),assets:i===4?[]:[{name:"horizon-windows-x64.zip",state:"uploaded"}]})))
assert.equal(l.filter(h,true,false)[0].id,"v2")
assert.equal(l.filter(h,true,true,"","preview")[0].id,"nightly")
for(let horizon of [false,true]){
 let p={h:horizon,key:"MiD-test",id:"v1",loader:horizon?"Rust":"Fabric"}
 for(let mode of [0,1,2]){
 let cmds=l.launch(p,{mode,name:"Test"},3,"default","")
 assert.equal(cmds.length,mode?0:horizon?1:2)
 if(!mode){
 assert.equal(cmds.flat().includes("3072"),!horizon)
 assert.equal(cmds.flat().includes("--account"),true)
 }
 }
 assert.equal(l.creation(p).length,horizon?4:1)
}
assert.equal(l.addresses("localhost:8888 --- test:65536").length,1)
assert.equal(l.searchRows("bad JSON").length,0)
assert.equal(l.searchRows('[{"slug":"sodium"}]')[0].id,"sodium")
assert(!l.newer("v0.1.0")&&l.newer("v0.1.1")&&!l.newer("0.1.1-rc"))
console.log("Catalog, command, account gating and update fixtures passed")
let p={key:"private",token:"secret",saves:"world",name:"user",id:"1.20.1",h:false,loader:"Fabric",build:""}
let code=l.recipe(p)
for(let s of ["private","secret","world","user"])assert(!code.includes(s))
assert.equal(l.parseRecipe(code,j,h).id,p.id)
assert.equal(l.parseRecipe(code.replace("Fabric","../"),j,h),null)
assert.equal(l.parseRecipe(code.replace("1.20.1","unknown"),j,h),null)
assert.equal(l.parseRecipe("not-json",j,h),null)
assert(l.compatible("Paper 1.20.1","1.20.1")&&!l.compatible("1.20.11","1.20.1"))
console.log("Sharing and server version checks passed")
