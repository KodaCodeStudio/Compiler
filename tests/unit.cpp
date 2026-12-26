#include "../status.h"
#include <QtTest>
class Test : public QObject {
    Q_OBJECT
private slots:
    void frames(){
        QCOMPARE(status::var(255).toHex(),QByteArray("ff01"));
        QCOMPARE(status::var(0xffffffff).toHex(),QByteArray("ffffffff0f"));
        QCOMPARE(status::frame("abc").toHex(),QByteArray("03616263"));
    }
};
QTEST_GUILESS_MAIN(Test)
#include "unit.moc"
