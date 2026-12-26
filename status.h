#pragma once
#include "policy.h"
#include <QtNetwork>
#include <optional>
namespace status {
    inline QByteArray var(quint32 v){
        QByteArray bytes;
        do{bytes+=char((v&127)|(v>=128?128:0));v>>=7;}while(v);
        return bytes;
    }
    inline QByteArray frame(QByteArray b){return var(b.size())+b;}
    inline QVariantMap measure(QString host,int port,int limit){
        std::array<int,3> samples{};
        QJsonObject info;
        for(int &ms:samples){
            QTcpSocket socket;
            QDeadlineTimer until(3000);
            auto read=[&](int n){
                QByteArray bytes;
                while(bytes.size()<n){
                    if(until.hasExpired()||(!socket.bytesAvailable()&&!socket.waitForReadyRead(int(until.remainingTime()))))return QByteArray{};
                    auto chunk=socket.read(n-bytes.size());if(chunk.isEmpty())return QByteArray{};
                    bytes+=chunk;
                }return bytes;
            };
            auto number=[&]{
                int total=0;
                for(int i=0;i<4;++i){
                    auto raw=read(1);if(raw.isEmpty())return -1;
                    unsigned char b=raw[0];total|=(b&127)<<(7*i);if(b<128)return total;
                }return -1;
            };
            socket.setReadBufferSize(1024*1024);
            socket.connectToHost(host,port);
            if(!socket.waitForConnected(1800))return {};
            auto packet=var(0)+var(0xffffffff)+frame(host.toUtf8())+char(port>>8)+char(port)+var(1);
            socket.write(frame(packet)+frame(var(0)));socket.flush();
            int length=number();if(length<3||length>1048576||number()!=0)return {};
            int size=number();if(size<2||size>length)return {};
            info=QJsonDocument::fromJson(read(size)).object();
            if(!info["version"].isObject())return {};
            auto echo=frame(var(1)+QByteArray::number(QRandomGenerator::global()->generate64(),16).rightJustified(16,'0').left(8));
            QElapsedTimer timer;timer.start();socket.write(echo);socket.flush();
            if(read(echo.size())!=echo)return {};
            ms=int(timer.elapsed());
        }
        int median=mid::ping(samples,limit);if(median<0)return {};
        return {{"address",host+":"+QString::number(port)},{"ms",median},
            {"online",info["players"].toObject()["online"].toInt(-1)},{"version",info["version"].toObject()["name"].toString().left(64)}};
    }
}
