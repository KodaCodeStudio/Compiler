import QtQuick
import QtQuick.Controls
import QtQuick.Layouts
import QtQuick.Dialogs
import QtQuick.Controls.Material
import MiD 1.0
import "Logic.js" as Logic

ApplicationWindow {
    id: app
    visible: true
    width: 1152
    height: 684
    minimumWidth: 860
    minimumHeight: 560
    title: "MiD Client"
    color: "#0b1020"
    font.family: "Segoe UI"
    font.pixelSize: 15
    property bool light: bridge.get("light","0")==="1"
    property bool violet: bridge.get("violet","0")==="1"
    property bool low: bridge.get("low","0")==="1"
    property color ink: light?"#0b1020":"#f4f6fc"
    property color accent: violet?"#a992ff":"#42d9ff"
    Material.theme: light?Material.Light:Material.Dark
    Material.accent: accent
    Material.background: light?"#f4f6fc":"#151b2b"
    property int page: 0
    property var pages: ["Home","Versions","Accounts","Explore","Profiles","Servers","Settings","Community"]
    property string cli: bridge.get("cli","")
    property var profiles: JSON.parse(bridge.get("profiles","[]"))
    property var accounts: JSON.parse(bridge.get("accounts","[]"))
    property string key: bridge.get("selected","")
    property string who: bridge.get("who","")
    property var user: accounts.find(x=>x.key===who)||null
    property var selected: profiles.find(x=>x.key===key)||null
    property var ready: profiles.filter(x=>x.ready)
    property int ram: Math.min(bridge.maxRam,Number(bridge.get("ram","3")))
    property string resolution: bridge.get("res","default")
    property var javaRows: []
    property var horizonRows: []
    property bool loadingH: false
    property bool horizon: edition.currentIndex===1
    property var catalog: horizon?horizonRows:javaRows
    property var queue: []
    property var callback: null
    property string progress: ""
    property string message: ""
    property var acceptAction: null
    property var results: []
    property var servers: []
    property var pending: []
    property bool scanning: false
    property string provider: selected&&selected.h?"horizon":sourceBox.currentText
    property string output: ""
    property int count: bridge.launches()
    property string updateText: ""
    function tell(s){message=s;notice.open()}
    function ask(s,fn){confirmText.text=s;acceptAction=fn;confirmation.open()}
    function choose(k){servers=[];key=k;bridge.put("selected",k);results=[]}
    function selectUser(k){who=k;bridge.put("who",k)}
    function save(list){profiles=list;bridge.put("profiles",JSON.stringify(list))}
    function saveUsers(list){accounts=list;bridge.put("accounts",JSON.stringify(list))}
    function sendSocial(action){
        if(!community.request(origin.text,action,peer.text,bodyText.text,Number(reportId.text)||0))tell("Check the saved key and origin or wait for the previous request.")
    }
    Connections {
        target:community
        function onResult(ok,inbox,data){
            if(!ok){tell("Community request failed. Check credentials, friendship and server availability.");return}
            if(!inbox){bodyText.clear();tell("Community action completed.");return}
            mail.text=data.contacts.map(c=>c[0]+(c[1]?" · friend":" · incoming request")).join("\n")+"\n\n"+data.messages.map(m=>"#"+m[0]+"    "+m[1]+"    "+m[2]).join("\n")
        }
    }
    function go(n){
        if(bridge.busy)return
        page=n
        if(n===1&&javaRows.length===0)bridge.fetch("java",1)
        if(n===1&&horizon&&horizonRows.length===0)refreshH()
    }
    function refreshH(){
        if(loadingH)return
        horizonRows=[];loadingH=true;bridge.fetch("horizon",1)
    }
    function run(cmds,fn){
        if(bridge.busy||!cmds.length)return
        if(!cli){page=6;tell("Choose the official horizon-launcher.exe in Settings first.");return}
        callback=fn;queue=cmds.slice();step()
    }
    function step(){
        let cmd=queue.shift()
        let label=cmd[0]==="play"?"play":cmd.includes("search")?"search":cmd.includes("list")?"view":"task"
        progress=label==="play"?"Starting / playing…":cmd.slice(0,2).join(" ")+"…"
        if(!bridge.run(label,cmd)){progress="";queue=[];tell("Cannot start Horizon. Check Settings.")}
    }
    property var pendingVersion: null
    property var builds: []
    function requestVersion(row){
        if(horizon||loader.currentIndex===0){
            ask("Create "+(horizon?"Horizon ":"Java ")+row.id+"? This can download game files and prepare resources.",()=>install(row,""))
            return
        }
        pendingVersion=row
        bridge.builds(loader.currentText,row.id)
        tell("Checking "+loader.currentText+" metadata for "+row.id)
    }
    function install(row,buildId){
        let p={h:horizon,id:row.id,mc:row.mc,key:bridge.uuid(),loader:horizon?"Rust":loader.currentText,
            build:buildId,ready:false,name:row.id}
        if(p.build&&!/^[a-zA-Z0-9][a-zA-Z0-9._+-]*$/.test(p.build)){tell("Invalid loader build.");return}
        if(p.id==="nightly"){tell("Nightly is a moving tag. Choose a pinned release.");return}
        run(Logic.creation(p),function(){save(profiles.concat([p]));choose(p.key);page=4;tell("Profile created. Start it here once to finish setup.")})
    }
    function play(p,address){
        if(bridge.busy)return
        if(!p){go(1);return}
        if(!user||user.mode!==0){page=2;tell("Choose a signed-in Microsoft Java owner. Local profiles are preview only.");return}
        if(!p.h&&(ram<1||bridge.freeRam()<ram*1024+512)){page=6;tell("Low free memory. Close applications or lower the Java heap.");return}
        if(p.h&&bridge.freeRam()<1024){tell("Less than 1 GiB available. Free memory before launch.");return}
        run(Logic.launch(p,user,ram,resolution,address),function(){
            count=bridge.launches()
            save(profiles.map(x=>x.key===p.key?Object.assign({},x,{ready:true}):x));choose(p.key);page=0
        })
    }
    function makeCopy(profile){
        let p=Object.assign({},profile,{key:bridge.uuid(),ready:false})
        run(Logic.creation(p),function(){save(profiles.concat([p]));choose(p.key);tell("New instance created without worlds, mods or private settings.")})
    }
    function mod(action,id){
        if(!selected)return
        if(!/^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,120}$/.test(id)){tell("Enter a project ID or slug.");return}
        let args=["mods",action,id,"--instance",selected.key]
        if(action==="install"){
            args.push("--source",provider)
            if(kind.currentText==="datapack"){
                if(!/^[a-zA-Z0-9_ ][a-zA-Z0-9_ -]{0,60}$/.test(world.text)){tell("Enter a world folder name.");return}
                args.push("--world",world.text)
        }}
        let fn=function(){run([args],function(){tell(action+" completed for "+id);results=[]})}
        if(["install","update","enable","remove"].includes(action))
        ask(action+" "+id+" in "+selected.name+"? Mods and dependencies can run code with your permissions. Only proceed with trusted projects. Changes can affect saves.",fn)
        else fn()
    }
    function scanNext(){
        if(!pending.length){scanning=false;if(!servers.length)tell("No stable servers within the limit.");return}
        let pair=pending.shift();bridge.probe(pair[0],pair[1],threshold.value)
    }
    Connections {
        target: bridge
        function onDone(label,ok,result){
            let last=progress;progress=""
            if(!ok){queue=[];callback=null;tell("Failed or cancelled at "+last+" Check the official launcher's logs, version and sign-in. Earlier steps may remain.");return}
            if(queue.length){step();return}
            let fn=callback;callback=null;if(fn)fn(result)
        }
        function onAvailable(family,game,choices){
            if(page!==1||horizon||!pendingVersion||game!==pendingVersion.id||family!==loader.currentText)return
            notice.close()
            if(!choices.length){tell("No matching builds returned. Check network or choose another loader.");return}
            builds=choices;buildBox.currentIndex=0;pickBuild.open()
        }
        function onResponse(kind,page,data){
            if(!data){if(kind==="horizon")loadingH=false;tell("Cannot load "+kind+". Check network or API limits.");return}
            if(kind==="java"&&data.versions)javaRows=Logic.javaRows(data)
            if(kind==="horizon"){
                horizonRows=horizonRows.concat(Logic.horizonRows(data))
                if(data.length===100&&page<50)bridge.fetch(kind,page+1)
                else loadingH=false
            }
            if(kind==="update")updateText=(Logic.newer(data.tag_name)?"Update available · ":"Latest release · ")+data.tag_name+"\n"+String(data.body||"").slice(0,3000)
        }
        function onMeasured(result){
            if(result.address&&(!onlyMatch.checked||(selected&&Logic.compatible(result.version,selected.mc))))servers=servers.concat([result]).sort((a,b)=>a.ms-b.ms)
            scanNext()
        }
    }
    Component.onCompleted: if(bridge.get("welcome","")==="")welcome.open()
    onClosing: function(close){if(bridge.busy){close.accepted=false;tell("Wait for the running command or close the game first.")}}
    Shortcut { sequence: "Ctrl+M";onActivated: menu.open() }
    Shortcut { sequence: "Escape";onActivated: go(0) }
    Shortcut { sequence: "Ctrl+1";onActivated: go(1) }
    Shortcut { sequence: "Ctrl+2";onActivated: go(2) }
    Shortcut { sequence: "Ctrl+3";onActivated: go(3) }
    Shortcut { sequence: "Ctrl+4";onActivated: go(4) }
    Shortcut { sequence: "Ctrl+5";onActivated: go(5) }
    Shortcut { sequence: "Ctrl+7";onActivated: go(7) }
    Shortcut { sequence: "Ctrl+6";onActivated: go(6) }
    Image { anchors.fill:parent;source:"qrc:/assets/Aurora.png";fillMode:Image.PreserveAspectCrop }
    Rectangle {anchors.fill:parent;visible:page!==0;color:light?"#f0f4f6fc":"#ed0b1020"}
    Component {
        id:versionDelegate
        ItemDelegate {
            required property var modelData
            width: ListView.view.width
            text:modelData.id+"     ·     "+modelData.type+(horizon?"     ·     Minecraft "+modelData.mc:"")
            onClicked:requestVersion(modelData)
    }}
    component Heading: Label {font.pixelSize:22;font.bold:true;color:ink}
    component Note: Label {Layout.fillWidth:true;wrapMode:Text.WordWrap;opacity:0.82;textFormat:Text.PlainText}
    component Bar: RowLayout {Layout.fillWidth:true;spacing:12}
    Item {
        anchors.fill:parent;visible:page===0
        Rectangle {width:parent.height*.26;height:width*.12;radius:width/2;color:"#74050c20";anchors.horizontalCenter:parent.horizontalCenter;y:parent.height*.718}
        Avatar {
            id:doll
            height:parent.height*.62;width:height*.66
            y:parent.height*.12;anchors.horizontalCenter:parent.horizontalCenter
            skin:user?user.skin:""
            property real angle:-22
            property real drift:0
            yaw:angle+drift
            SequentialAnimation on drift {
                running: !low&&page===0&&!drag.pressed&&app.active;loops:Animation.Infinite
                NumberAnimation {to:4;duration:2600;easing.type:Easing.InOutSine}
                NumberAnimation {to:-4;duration:2600;easing.type:Easing.InOutSine}
            }
            MouseArea {id:drag;anchors.fill:parent;cursorShape:pressed?Qt.ClosedHandCursor:Qt.OpenHandCursor
                property real start:0
                onPressed: function(mouse){start=mouse.x}
                onPositionChanged: function(mouse){if(pressed){doll.angle+=(mouse.x-start)*.7;start=mouse.x}}
            }
        }
        Button {
            id:playButton
            anchors.centerIn:parent;anchors.verticalCenterOffset:parent.height*.36
            width:Math.max(208,app.width*.20);height:Math.max(58,app.width*.052)
            enabled:!bridge.busy
            contentItem:Text {text:bridge.busy?progress:"▶   PLAY";font.bold:true;font.pixelSize:19;font.letterSpacing:bridge.busy?0:3;color:"#081935";horizontalAlignment:Text.AlignHCenter;verticalAlignment:Text.AlignVCenter;elide:Text.ElideRight}
            background:Rectangle {radius:13;border.color:"#95ffffff";gradient:Gradient {orientation:Gradient.Horizontal;GradientStop{position:0;color:"#94f8ff"} GradientStop{position:1;color:app.accent}}
                opacity:playButton.down ? 0.78 : 1}
            onClicked:play(selected&&selected.ready?selected:null,"")
        }
        ComboBox {
            anchors.left:playButton.right;anchors.leftMargin:18;anchors.verticalCenter:playButton.verticalCenter
            width:Math.min(240,app.width*.24);model:ready.map(p=>Logic.profileLabel(p))
            currentIndex:ready.findIndex(x=>x.key===key)
            displayText:currentIndex<0?"Versions":currentText
            enabled:!bridge.busy&&ready.length>0
            Material.theme:Material.Dark
            background:Rectangle {radius:10;color:"#e008132e";border.color:"#5589caff"}
            onActivated: function(i){choose(ready[i].key)}
            ToolTip.visible:hovered;ToolTip.text:displayText
        }
    }
    ToolButton {
        id:menuButton;x:16;y:10;enabled:!bridge.busy
        text:"☰   MiD";font.bold:true;Material.foreground:app.page===0?"white":app.ink
        onClicked:menu.open()
        Menu {id:menu;y:menuButton.height
            Repeater {model:pages;MenuItem {required property string modelData;required property int index;text:modelData+(index?"     Ctrl+"+index:"     Esc");onTriggered:go(index)}}
    }}
    ColumnLayout {
        visible:page!==0;enabled:!bridge.busy
        anchors.fill:parent;anchors.margins:44;anchors.topMargin:66;anchors.bottomMargin:56
        spacing:12
        Bar {
            Heading {text:pages[page];font.pixelSize:30;Layout.fillWidth:true}
            Label {text:user?user.name:"No account"}
            Button {text:"Home   Esc";onClicked:go(0)}
        }
        StackLayout {
            currentIndex:app.page-1;Layout.fillHeight:true;Layout.fillWidth:true
            ColumnLayout {
                Bar {
                    ComboBox {id:edition;model:["Java","Horizon"];onActivated:{all.checked=false;if(horizon&&!horizonRows.length)refreshH()}}
                    ComboBox {id:loader;visible:!horizon;model:["Vanilla","Fabric","Forge","NeoForge","Quilt"]}

                    Item {Layout.fillWidth:true}
                    Button {text:"Refresh";enabled:!horizon||!loadingH;onClicked:horizon?refreshH():bridge.fetch("java",1)}
                }
                Note {text:horizon?"Windows x64 releases · compatibility checked during preparation. Nightly is browse-only.":"Choose a loader and version to check builds. Final compatibility is determined upstream."}
                Heading {text:horizon&&loadingH?"Looking for stable builds…":"Recommended"}
                ListView {clip:true;Layout.fillWidth:true;Layout.preferredHeight:all.checked?54:275
                    model:horizon&&loadingH?[]:Logic.filter(catalog,horizon,false);delegate:versionDelegate
                    ScrollBar.vertical:ScrollBar{}}
                Bar {
                    CheckBox {id:all;text:"Show All Versions"}
                    TextField {id:query;visible:all.checked;placeholderText:"Search version";Layout.fillWidth:true}
                    ComboBox {id:typeBox;visible:all.checked;model:horizon?["all","stable","preview"]:["all","release","snapshot","old_beta","old_alpha"]}
                }
                ListView {visible:all.checked;clip:true;Layout.fillHeight:true;Layout.fillWidth:true
                    model:Logic.filter(catalog,horizon,true,query.text,typeBox.currentText||"all");delegate:versionDelegate;ScrollBar.vertical:ScrollBar{}}
                Item {visible:!all.checked;Layout.fillHeight:true}
            }
            ColumnLayout {
                Note {text:"Sign in through the official Horizon window. Add the exact signed-in Java name below. MiD never asks for passwords. Local names and skins are previews only."}
                Bar {
                    Button {text:"Open Horizon";enabled:!!cli;onClicked:bridge.gui()}
                    Button {text:"Signed-in accounts";onClicked:run([["account","list"]],s=>{output=s;details.open()})}
                    Button {text:"Refresh session";enabled:user!==null&&user.mode===0;onClicked:run([["account","refresh",user.name]],()=>tell("Session refreshed"))}
                    Button {text:"Sign out";enabled:user!==null&&user.mode===0;onClicked:ask("Sign out in Horizon?",()=>run([["account","sign-out",user.name]],()=>selectUser("")))}
                }
                Bar {
                    ComboBox {id:mode;model:["Microsoft","Ely.by","Offline"]}
                    TextField {id:username;placeholderText:"Java player name";maximumLength:16;Layout.fillWidth:true}
                    Button {text:"Add profile";enabled:/^[A-Za-z0-9_]{3,16}$/.test(username.text)
                        onClicked:{
                            let k=bridge.uuid();saveUsers(accounts.concat([{key:k,name:username.text,mode:mode.currentIndex,skin:"",uuid:bridge.offlineId(username.text)}]));selectUser(k)
                    }}
                }
                Note {text:mode.currentIndex===1?"Ely.by session integration is unavailable for both editions.":mode.currentIndex===2?"Offline play is disabled. The official launcher requires an owner session.":"Microsoft ownership is checked upstream on launch."}
                ListView {Layout.fillHeight:true;Layout.fillWidth:true;clip:true;model:accounts
                    delegate:ItemDelegate {required property var modelData;width:ListView.view.width;highlighted:who===modelData.key
                        text:modelData.name+"     ·     "+mode.model[modelData.mode]+(modelData.mode===2?"     "+modelData.uuid:"");onClicked:selectUser(modelData.key)}}
                Bar {
                    Button {text:"Choose 64×64 skin";enabled:!!user;onClicked:skinDialog.open()}
                    Button {text:"Forget local profile";enabled:!!user;onClicked:ask("Remove this name from MiD?",()=>{saveUsers(accounts.filter(x=>x.key!==who));selectUser("")})}
                }
            }
            ColumnLayout {
                Note {text:selected?selected.name+"   /   "+Logic.profileLabel(selected):"Select an instance in Profiles first."}
                Bar {
                    ComboBox {id:sourceBox;visible:!(selected&&selected.h);model:["modrinth","curseforge"];onActivated:results=[]}
                    ComboBox {id:kind;model:["mod","resource","shader","datapack","modpack"];onActivated:results=[]}
                    TextField {id:world;visible:kind.currentText==="datapack";placeholderText:"World folder";Layout.preferredWidth:125}
                    TextField {id:term;Layout.fillWidth:true;placeholderText:"Search compatible projects"}
                    Button {text:"Search";enabled:!!selected&&!term.text.startsWith("-")
                        onClicked:{
                            let args=["mods","search"];if(term.text.trim())args.push(term.text.trim())
                            run([args.concat(["--source",provider,"--kind",kind.currentText,"--instance",selected.key,"--json"])],s=>{
                                results=Logic.searchRows(s)
                                if(!results.length){output=s||"No matches";details.open()}
                            })
                    }}
                }
                ListView {Layout.fillHeight:true;Layout.fillWidth:true;clip:true;model:results
                    delegate:RowLayout {
                        required property var modelData
                        width:ListView.view.width
                        ColumnLayout {
                            Layout.fillWidth:true
                            Label {text:modelData.title+"   "+modelData.author+"   "+modelData.version;elide:Text.ElideRight;Layout.fillWidth:true;textFormat:Text.PlainText;font.bold:true}
                            Note {text:modelData.description;maximumLineCount:2;elide:Text.ElideRight}
                        }
                        Button {text:"Install";onClicked:mod("install",modelData.id)}
                }}
                Bar {
                    enabled:!!selected
                    Button {text:"Installed";onClicked:run([["mods","list","--instance",selected.key]],s=>{output=s;details.open()})}
                    TextField {id:project;placeholderText:"ID or slug";Layout.fillWidth:true}
                    ComboBox {id:actionBox;model:["install","enable","disable","update","remove"]}
                    Button {text:"Apply";onClicked:mod(actionBox.currentText,project.text.trim())}
                }
            }
            ColumnLayout {
                Note {text:"Select a profile and run it once. Successful launches add it to Home. The identifier also appears in Horizon."}
                ListView {Layout.fillWidth:true;Layout.fillHeight:true;model:profiles;clip:true
                    delegate:ItemDelegate {required property var modelData;width:ListView.view.width;highlighted:modelData.key===app.key
                        text:modelData.name+"    /    "+Logic.profileLabel(modelData)+(modelData.ready?"":"    ·    First launch needed")
                        onClicked:choose(modelData.key)}}
                Note {text:selected?selected.key:"No profiles created"}
                Bar {
                    TextField {id:shareCode;Layout.fillWidth:true;maximumLength:512;selectByMouse:true;placeholderText:"Version recipe · excludes mods, saves and accounts"}
                    Button {text:"Share";enabled:!!selected;onClicked:{shareCode.text=Logic.recipe(selected);shareCode.selectAll();shareCode.copy();tell("Recipe copied")}}
                    Button {text:"Import";onClicked:{
                            let p=Logic.parseRecipe(shareCode.text,javaRows,horizonRows)
                            if(!p){tell("Invalid recipe or version unavailable. Load the edition in Versions first.");return}
                            ask("Create "+Logic.profileLabel(p)+" from this recipe?",()=>makeCopy(p))
                    }}
                    Button {text:"Copy setup";enabled:!!selected;onClicked:ask("Create an empty instance with the same version request?",()=>makeCopy(selected))}
                }
                Bar {
                    Button {text:"New";onClicked:go(1)}
                    Button {text:"Launch";enabled:!!selected;onClicked:play(selected,"")}
                    TextField {id:nickname;placeholderText:"Local display name";maximumLength:32;Layout.fillWidth:true}
                    Button {text:"Rename";enabled:!!selected&&nickname.text.trim().length>0;onClicked:save(profiles.map(p=>p.key===key?Object.assign({},p,{name:nickname.text.trim()}):p))}
                    Button {text:"Delete";enabled:!!selected;onClicked:ask("Delete the upstream instance "+key+" including its local data? Back up saves first.",()=>run([["instance","delete",key]],()=>{save(profiles.filter(p=>p.key!==key));choose("")}))}
                }
            }
            ColumnLayout {
                Note {text:"Favorites · enter trusted hosts, one per line. Up to 32. Three status pings from this PC, sorted by median. Verify the advertised version before joining."}
                ScrollView {Layout.fillWidth:true;Layout.preferredHeight:105
                    TextArea {id:hosts;text:bridge.get("hosts","");placeholderText:"host or host:port";onTextChanged:bridge.put("hosts",text)}}
                Bar {
                    Label {text:"Maximum ping"}
                    SpinBox {id:threshold;from:10;to:500;value:Number(bridge.get("ping","80"));onValueModified:bridge.put("ping",String(value))}
                    Label {text:"ms"}
                    CheckBox {id:onlyMatch;checked:true;text:"Version match";enabled:!scanning;onToggled:servers=[]}
                    Button {text:scanning?"Measuring…":"Refresh";enabled:!scanning;onClicked:{pending=Logic.addresses(hosts.text);servers=[];scanning=true;scanNext()}}
                }
                ListView {Layout.fillWidth:true;Layout.fillHeight:true;clip:true;model:servers
                    delegate:ItemDelegate {required property var modelData;width:ListView.view.width
                        contentItem:Label {textFormat:Text.PlainText;text:modelData.ms+" ms     "+modelData.address+"    "+modelData.version+(modelData.online>=0?"    "+modelData.online+" online":"")+"    ·    Join";elide:Text.ElideRight}
                        enabled:selected!==null&&selected.ready;onClicked:play(selected,modelData.address)}}
            }
            ColumnLayout {
                Note {text:cli||"Choose the official Windows x64 Horizon launcher. Both editions use it." ;elide:Text.ElideMiddle;maximumLineCount:1}
                Bar {
                    Button {text:"Installation guide";onClicked:bridge.official()}
                    Button {text:"Choose executable";onClicked:cliDialog.open()}
                    Button {text:"Open Horizon";enabled:!!cli;onClicked:bridge.gui()}
                }
                Bar {
                    Label {text:"Java heap · "+ram+" GiB"}
                    Slider {Layout.fillWidth:true;from:1;to:Math.max(1,bridge.maxRam);stepSize:1;value:ram;enabled:bridge.maxRam>1
                        onMoved:{ram=Math.round(value);bridge.put("ram",String(ram))}}
                    ComboBox {model:["default","1280x720","1600x900","1920x1080","2560x1440"];currentIndex:model.indexOf(resolution);onActivated:{resolution=currentText;bridge.put("res",resolution)}}
                }
                Note {text:"Recommended "+Math.min(3,bridge.maxRam)+" GiB. Total process usage can exceed heap. Reserving 1 GiB cannot prevent all out-of-memory failures. Horizon has no JVM cap."}
                Bar {
                    CheckBox {text:"Low effects";checked:low;onToggled:{low=checked;bridge.put("low",low?"1":"0")}}
                    CheckBox {text:"Light panels";checked:light;onToggled:{light=checked;bridge.put("light",light?"1":"0")}}
                    CheckBox {text:"Violet";checked:violet;onToggled:{violet=checked;bridge.put("violet",violet?"1":"0")}}
                }
                Note {text:bridge.cpu+"   ·   Successful CLI play commands   "+count}
                Bar {
                    Label {text:"MiD Client   0.1.0"}
                    Button {text:"Check updates";onClicked:bridge.fetch("update",1)}
                    Button {text:"GitHub Releases";onClicked:bridge.openRelease()}
                }
                ScrollView {Layout.fillHeight:true;Layout.fillWidth:true
                    TextArea {readOnly:true;text:updateText;textFormat:TextEdit.PlainText;wrapMode:TextEdit.Wrap}}
            }
            ColumnLayout {
                Note {text:"Private community · opt in with an operator-issued MiD key. Never enter a game token. Requests become friendships when both members request each other."}
                Bar {
                    TextField {id:origin;Layout.fillWidth:true;text:bridge.get("origin","http://127.0.0.1:7070");placeholderText:"https://community.example.org";onTextChanged:mail.text=""}
                    TextField {id:secret;echoMode:TextInput.Password;maximumLength:64;placeholderText:"Community key"}
                    Button {text:"Save key";onClicked:{
                            if(community.saveKey(origin.text,secret.text)){bridge.put("origin",origin.text);tell("Saved in Windows Credential Manager.")}
                            else tell("Expected an HTTPS origin and a 64-character lowercase hex key.")
                            secret.clear()
                    }}
                    Button {text:"Forget";onClicked:{mail.text="";tell(community.forget(origin.text)?"Credential removed":"No credential removed")}}
                }
                Bar {
                    TextField {id:peer;Layout.fillWidth:true;maximumLength:24;placeholderText:"Member name"}
                    Repeater {model:["request","remove","block","inbox"]
                        Button {required property string modelData;text:modelData;onClicked:sendSocial(modelData)}}
                }
                ScrollView {Layout.fillHeight:true;Layout.fillWidth:true
                    TextArea {id:mail;readOnly:true;textFormat:TextEdit.PlainText;wrapMode:TextEdit.Wrap;placeholderText:"Refresh with Inbox to see contacts and incoming messages."}}
                Bar {
                    TextField {id:bodyText;Layout.fillWidth:true;maximumLength:1000;placeholderText:"Message a friend"}
                    Button {text:"Send";enabled:bodyText.text.trim().length>0;onClicked:sendSocial("message")}
                    TextField {id:reportId;Layout.preferredWidth:110;placeholderText:"Message #";validator:IntValidator{bottom:1}}
                    Button {text:"Report";enabled:reportId.acceptableInput;onClicked:sendSocial("report")}
                }
            }

        }
    }
    Row {visible:bridge.busy&&page!==0;anchors.bottom:parent.bottom;anchors.horizontalCenter:parent.horizontalCenter;spacing:12
        BusyIndicator {running:bridge.busy}
        Label {text:progress;anchors.verticalCenter:parent.verticalCenter}
        Button {visible:progress!=="Starting / playing…";text:"Cancel step";onClicked:bridge.cancel()}}
    FileDialog {id:cliDialog;nameFilters:["Horizon (horizon-launcher.exe)"]
        onAccepted:{if(bridge.configure(selectedFile))cli=bridge.get("cli","");else tell("Choose horizon-launcher.exe")}}
    FileDialog {id:skinDialog;nameFilters:["Skin (*.png)"]
        onAccepted:{let path=bridge.skinFile(selectedFile);if(!path){tell("Expected a 64×64 PNG.");return}
            saveUsers(accounts.map(x=>x.key===who?Object.assign({},x,{skin:path}):x))}}
    Dialog {id:pickBuild;anchors.centerIn:parent;modal:true;width:410
        title:loader.currentText+" · "+(pendingVersion?pendingVersion.id:"")
        standardButtons:Dialog.Ok|Dialog.Cancel
        contentItem:ComboBox {id:buildBox;model:app.builds}
        onAccepted:if(buildBox.currentText)install(pendingVersion,buildBox.currentText)}
    Dialog {id:welcome;anchors.centerIn:parent;width:490;modal:true;title:"Welcome to MiD Client"
        standardButtons:Dialog.Ok
        contentItem:ColumnLayout {
            Image {source:"qrc:/assets/logo-transparent.png";Layout.preferredHeight:74;Layout.fillWidth:true;fillMode:Image.PreserveAspectFit}
            Note {text:"Open ☰ MiD or Ctrl+M for the menu. Choose the official Horizon launcher in Settings, sign in under Accounts, then create a version. Press Esc to return Home."}}
        onAccepted:{bridge.put("welcome","1");go(6)}}
    Dialog {id:confirmation;anchors.centerIn:parent;modal:true;width:460;title:"Confirm"
        standardButtons:Dialog.Ok|Dialog.Cancel
        contentItem:Label {id:confirmText;wrapMode:Text.WordWrap;textFormat:Text.PlainText}
        onAccepted:if(acceptAction)acceptAction()}
    Dialog {id:details;anchors.centerIn:parent;width:app.width*.78;height:app.height*.7;modal:true;title:"Horizon output";standardButtons:Dialog.Close
        contentItem:ScrollView {TextArea {text:output;readOnly:true;textFormat:TextEdit.PlainText;wrapMode:TextEdit.Wrap;selectByMouse:true}}
        onClosed:output=""}
    Popup {id:notice;width:Math.min(620,app.width*.8);x:(app.width-width)/2;y:40
        contentItem:Label {text:message;wrapMode:Text.WordWrap;textFormat:Text.PlainText}
        onOpened:hideTimer.restart()
        Timer {id:hideTimer;interval:6000;onTriggered:notice.close()}}
}
