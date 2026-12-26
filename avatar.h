#pragma once
#include <QQuickPaintedItem>
#include <QPainter>
#include <QMatrix4x4>
#include <QImageReader>
#include <algorithm>
// Orthographic cuboids. Each visible plane maps a separate region of the skin atlas.
class Avatar : public QQuickPaintedItem {
    Q_OBJECT
    Q_PROPERTY(qreal yaw MEMBER yaw NOTIFY changed)
    Q_PROPERTY(QString skin MEMBER skin NOTIFY changed)
    qreal yaw=-22;
    QString skin,loaded;
    QImage atlas;
public:
    Avatar(QQuickItem *parent=nullptr):QQuickPaintedItem(parent){
        connect(this,&Avatar::changed,this,[this]{
            if(loaded!=skin){
                loaded=skin; atlas={};
                if(!skin.isEmpty()){
                    QImageReader reader(skin,"png");
                    if(reader.size()==QSize(64,64)) atlas=reader.read();
            }}
            update();});
    }
    signals: void changed();
public:
    void paint(QPainter *p) override {
        struct Plane {float z;QPolygonF corners;QRect uv; QColor color;int shade;};
        QList<Plane> planes;
        QMatrix4x4 m;m.rotate(8,1,0,0);m.rotate(yaw,0,1,0);
        using V=QVector3D;
        auto box=[&](float x,float y,int w,int h,int d,int u,int v,QColor color){
            auto face=[&](V center,V a,V b,QRect uv){
                auto normal=m.mapVector(V::crossProduct(b,a)).normalized();
                if(normal.z()<=0)return;
                QPolygonF poly;
                for(auto offset:{-a-b,a-b,a+b,-a+b}){
                    V t=m.map(center+offset);poly<<QPointF(t.x(),-t.y());}
                planes.append(Plane{m.map(V(x,y,0)).z(),poly,uv,color,int(85*(1-normal.z())+25*(1-normal.y()))});
            };
            V c(x,y,0),a(w/2.f,0,0),b(0,-h/2.f,0),f(0,0,d/2.f);
            face(c+f,a,b,{u+d,v+d,w,h});face(c-f,-a,b,{u+2*d+w,v+d,w,h});
            face(c+a,-f,b,{u+d+w,v+d,d,h});face(c-a,f,b,{u,v+d,d,h});
            face(c-b,a,f,{u+d,v,w,d});face(c+b,a,-f,{u+d+w,v,w,d});
        };
        box(0,12,8,8,8,0,0,QColor("#acc0de"));box(0,2,8,12,4,16,16,QColor("#436089"));
        box(-6,2,4,12,4,40,16,QColor("#7793ba"));box(6,2,4,12,4,32,48,QColor("#7793ba"));
        box(-2,-10,4,12,4,0,16,QColor("#29395c"));box(2,-10,4,12,4,16,48,QColor("#29395c"));
        std::sort(planes.begin(),planes.end(),[](auto &a,auto &b){return a.z<b.z;});
        p->translate(width()/2,height()/2);auto s=std::min(width()/21,height()/34);p->scale(s,s);
        for(auto &face:planes){
            auto &q=face.corners;auto a=q[1]-q[0],b=q[3]-q[0];
            p->save();p->setTransform(QTransform(a.x(),a.y(),b.x(),b.y(),q[0].x(),q[0].y()),true);
            QRectF r(0,0,1,1);p->fillRect(r,face.color);
            if(!atlas.isNull())p->drawImage(r,atlas,face.uv);
            p->fillRect(r,QColor(2,7,21,face.shade));p->restore();
        }
    }
};
