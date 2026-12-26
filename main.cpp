#include <QXmlStreamReader>
#include "community.h"
#include <QtQuick>
#include <QtConcurrent>
#include <QtSql>
#include "avatar.h"
#include "status.h"
#ifdef Q_OS_WIN
#include <windows.h>
#endif
class Engine:public QObject {
    Q_OBJECT
    Q_PROPERTY(bool busy READ busy NOTIFY state)
    Q_PROPERTY(int maxRam READ maxRam CONSTANT)
    Q_PROPERTY(QString root READ root CONSTANT)
    Q_PROPERTY(QString cpu READ cpu CONSTANT)
    QNetworkAccessManager net;
    QProcess process;
    QSettings prefs;
    QByteArray output;
    QString operation;
    bool active=false;
    QSqlDatabase db;
public:
    QString root()const{return QStandardPaths::writableLocation(QStandardPaths::AppLocalDataLocation);}
    QString cpu()const{return QSysInfo::currentCpuArchitecture()+" / "+QSysInfo::prettyProductName();}
    bool busy()const{return active;}
    int memory(bool available)const{
#ifdef Q_OS_WIN
        MEMORYSTATUSEX mem{};mem.dwLength=sizeof(mem);
        if(GlobalMemoryStatusEx(&mem))return int((available?mem.ullAvailPhys:mem.ullTotalPhys)/(1024*1024));
#endif
        return 0;
    }
    int maxRam()const{return mid::ceiling((memory(false)+512)/1024);}
    Q_INVOKABLE int freeRam()const{return memory(true);}
    Q_INVOKABLE QString get(QString key,QString fallback=QString())const{return prefs.value(key,fallback).toString();}
    Q_INVOKABLE void put(QString key,QString value){prefs.setValue(key,value);}
    Q_INVOKABLE QString uuid(){return "MiD-"+QUuid::createUuid().toString(QUuid::Id128);}
    Q_INVOKABLE QString offlineId(QString name){
        auto bytes=QCryptographicHash::hash(("OfflinePlayer:"+name).toUtf8(),QCryptographicHash::Md5);
        bytes[6]=char((bytes[6]&15)|48);bytes[8]=char((bytes[8]&63)|128);
        return QUuid::fromRfc4122(bytes).toString(QUuid::WithoutBraces);
    }
    Q_INVOKABLE QString skinFile(QUrl url){
        QImageReader in(url.toLocalFile(),"png");
        if(in.size()!=QSize(64,64))return {};
        auto file=root()+"/"+uuid()+".png";
        return in.read().save(file)?file:QString{};
    }
    Q_INVOKABLE bool configure(QUrl url){
        QFileInfo f(url.toLocalFile());
        if(!f.isFile()||f.fileName().toLower()!="horizon-launcher.exe")return false;
        put("cli",f.absoluteFilePath());return true;
    }
    Q_INVOKABLE void official(){QDesktopServices::openUrl(QUrl("https://playhorizon.dev/docs/install"));}
    Q_INVOKABLE void openRelease(){QDesktopServices::openUrl(QUrl("https://github.com/midxbro/MiD-CLIENT/releases"));}
    Q_INVOKABLE void gui(){
        if(!get("cli").isEmpty())QProcess::startDetached(get("cli"),QStringList{});
    }
    Q_INVOKABLE void probe(QString host,int port,int limit){
        auto watch=new QFutureWatcher<QVariantMap>(this);
        connect(watch,&QFutureWatcherBase::finished,this,[this,watch]{emit measured(watch->result());watch->deleteLater();});
        watch->setFuture(QtConcurrent::run(status::measure,host,port,limit));
    }
    Q_INVOKABLE void builds(QString loader,QString game){
        QString url;
        if(loader=="Fabric")url="https://meta.fabricmc.net/v2/versions/loader/";
        else if(loader=="Quilt")url="https://meta.quiltmc.org/v3/versions/loader/";
        else if(loader=="Forge")url="https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml";
        else if(loader=="NeoForge")url="https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml";
        else return;
        bool xml=url.endsWith(".xml");
        if(!xml)url+=QString::fromLatin1(QUrl::toPercentEncoding(game));
        QNetworkRequest req{QUrl(url)};
        req.setTransferTimeout(25000);
        auto reply=net.get(req);
        connect(reply,&QNetworkReply::finished,this,[this,reply,loader,game,xml]{
            auto bytes=reply->readAll();
            QStringList choices;
            if(reply->error()==QNetworkReply::NoError && bytes.size()<16*1024*1024){
                if(xml){
                    QString prefix=game+"-";
                    if(loader=="NeoForge"){
                        auto parts=game.split('.');
                        if(parts.size()>=2&&parts[0]=="1"&&parts[1].toInt()>=20)
                        prefix=parts[1]+"."+parts.value(2,"0")+".";
                        else prefix=game+".";
                    }
                    QXmlStreamReader reader(bytes);
                    while(!reader.atEnd()){
                        reader.readNext();
                        if(reader.isStartElement()&&reader.name()==u"version"){
                            auto v=reader.readElementText();
                            if(v.startsWith(prefix))choices.prepend(loader=="Forge"?v.mid(prefix.size()):v);
                    }}
                    if(reader.hasError())choices.clear();
                }else{
                    for(auto v:QJsonDocument::fromJson(bytes).array()){
                        auto id=v.toObject()["loader"].toObject()["version"].toString();
                        if(!id.isEmpty())choices.append(id);
                }}
            }
            choices.removeDuplicates();
            emit available(loader,game,choices);
            reply->deleteLater();
        });
    }
    Q_INVOKABLE void fetch(QString kind,int page=1){
        QString url;
        if(kind=="java")url="https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
        else if(kind=="horizon"&&page>=1&&page<=50)url="https://api.github.com/repos/horizon-rust/horizon/releases?per_page=100&page="+QString::number(page);
        else if(kind=="update")url="https://api.github.com/repos/midxbro/MiD-CLIENT/releases/latest";
        else return;
        QNetworkRequest req{QUrl(url)};
        req.setHeader(QNetworkRequest::UserAgentHeader,"MiDClient/0.1.0");
        req.setAttribute(QNetworkRequest::RedirectPolicyAttribute,QNetworkRequest::SameOriginRedirectPolicy);
        req.setTransferTimeout(30000);
        auto reply=net.get(req);
        connect(reply,&QNetworkReply::downloadProgress,reply,[reply](qint64 n,qint64){if(n>16*1024*1024)reply->abort();});
        connect(reply,&QNetworkReply::finished,this,[this,reply,kind,page]{
            auto data=QJsonDocument::fromJson(reply->readAll());
            emit response(kind,page,reply->error()==QNetworkReply::NoError?data.toVariant():QVariant{});
            reply->deleteLater();
        });
    }
    Q_INVOKABLE bool run(QString label,QStringList args){
        if(active||get("cli").isEmpty()||args.isEmpty())return false;
        active=true;operation=label;output.clear();emit state();
        process.start(get("cli"),args);return true;
    }
    Q_INVOKABLE void cancel(){if(active&&operation!="play")process.kill();}
    void finish(bool ok){
        if(!active)return;
        active=false;
        auto label=operation;
        auto result=QString::fromUtf8(output+process.readAllStandardOutput()).left(250000);
        output.clear();
        if(label=="play"){
            QSqlQuery q(db);q.prepare("insert into launches values(datetime('now'),?)");q.addBindValue(int(ok));q.exec();
        }
        emit state();emit done(label,ok,ok?result:QString{});
    }
    Q_INVOKABLE int launches(){
        QSqlQuery q("select count(*) from launches where success=1",db);return q.next()?q.value(0).toInt():-1;
    }
    Engine(){
        QDir().mkpath(root());
        db=QSqlDatabase::addDatabase("QSQLITE");db.setDatabaseName(root()+"/history.db");
        if(db.open())QSqlQuery(db).exec("create table if not exists launches(time text,success integer)");
        process.setStandardErrorFile(QProcess::nullDevice());
        connect(&process,&QProcess::readyReadStandardOutput,this,[this]{
            auto data=process.readAllStandardOutput();
            if(operation=="view"||operation=="search"||operation=="inventory")output+=data.left(std::max<qsizetype>(0,250000-output.size()));
        });
        connect(&process,&QProcess::finished,this,[this](int code,QProcess::ExitStatus status){finish(code==0&&status==QProcess::NormalExit);});
        connect(&process,&QProcess::errorOccurred,this,[this](auto error){if(error==QProcess::FailedToStart)finish(false);});
    }
signals:
    void available(QString loader,QString game,QStringList choices);
    void state();
    void done(QString label,bool ok,QString result);
    void response(QString kind,int page,QVariant data);
    void measured(QVariantMap result);
};
int main(int argc,char**argv){
    QGuiApplication app(argc,argv);
    app.setOrganizationName("MiD");app.setApplicationName("MiD Client");
    app.setWindowIcon(QIcon(":/assets/app-icon.png"));
    QLockFile lock(QDir::tempPath()+"/MiDClient-"+qEnvironmentVariable("USERNAME")+".lock");
    lock.setStaleLockTime(0);if(!lock.tryLock())return 2;
    qmlRegisterType<Avatar>("MiD",1,0,"Avatar");
    Engine engine;Community community;QQmlApplicationEngine ui;
    ui.rootContext()->setContextProperty("community",&community);
    ui.rootContext()->setContextProperty("bridge",&engine);
    ui.load(QUrl("qrc:/Main.qml"));if(ui.rootObjects().isEmpty())return 1;
    if(app.arguments().contains("--smoke"))QTimer::singleShot(800,&app,&QCoreApplication::quit);
    return app.exec();
}
#include "main.moc"
