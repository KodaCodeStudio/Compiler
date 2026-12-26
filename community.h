#pragma once
#include <QtNetwork>
#ifdef Q_OS_WIN
#include <windows.h>
#include <wincred.h>
#endif

// Dedicated community credential, scoped to the exact origin. No game account data.
class Community : public QObject {
    Q_OBJECT
    QNetworkAccessManager network;
    bool pending = false;
    static QString target(const QString &origin) { return "MiDCommunity/" + origin; }
    static bool valid(const QString &origin) {
        if (origin == "http://127.0.0.1:7070") return true;
        QUrl url(origin, QUrl::StrictMode);
        return url.isValid() && url.scheme() == "https" && !url.host().isEmpty()
            && url.userInfo().isEmpty() && url.path().isEmpty()
            && !url.hasQuery() && !url.hasFragment() && origin.size() < 240;
    }
public:
    Q_INVOKABLE bool saveKey(QString origin, QString secret) {
        if (!valid(origin) || !QRegularExpression("^[0-9a-f]{64}$").match(secret).hasMatch())
            return false;
#ifdef Q_OS_WIN
        auto name = target(origin).toStdWString();
        auto bytes = secret.toLatin1();
        CREDENTIALW entry{};
        entry.Type = CRED_TYPE_GENERIC;
        entry.TargetName = name.data();
        entry.CredentialBlob = reinterpret_cast<LPBYTE>(bytes.data());
        entry.CredentialBlobSize = DWORD(bytes.size());
        entry.Persist = CRED_PERSIST_LOCAL_MACHINE;
        bool saved = CredWriteW(&entry, 0);
        SecureZeroMemory(bytes.data(), bytes.size());
        return saved;
#else
        return false;
#endif
    }
    Q_INVOKABLE bool forget(QString origin) {
#ifdef Q_OS_WIN
        return valid(origin) && CredDeleteW(target(origin).toStdWString().c_str(), CRED_TYPE_GENERIC, 0);
#else
        return false;
#endif
    }
    Q_INVOKABLE bool request(QString origin, QString action, QString peer, QString body, int message) {
        if (pending || !valid(origin)) return false;
        QByteArray key;
#ifdef Q_OS_WIN
        PCREDENTIALW entry = nullptr;
        if (!CredReadW(target(origin).toStdWString().c_str(), CRED_TYPE_GENERIC, 0, &entry))
            return false;
        key = QByteArray(reinterpret_cast<char *>(entry->CredentialBlob), entry->CredentialBlobSize);
        CredFree(entry);
#endif
        if (key.size() != 64) return false;
        bool inbox = action == "inbox";
        QNetworkRequest req{QUrl(origin + (inbox ? "/inbox" : "/action"))};
        req.setAttribute(QNetworkRequest::RedirectPolicyAttribute,QNetworkRequest::ManualRedirectPolicy);
        req.setTransferTimeout(15000);
        req.setRawHeader("Authorization", "Bearer " + key);
        req.setHeader(QNetworkRequest::ContentTypeHeader, "application/json");
        QJsonObject data{{"action",action},{"peer",peer},{"message",message}};
        if (action == "message") data.insert("body",body);
        auto reply = inbox ? network.get(req) : network.post(req,QJsonDocument(data).toJson());
        pending = true;
        connect(reply,&QNetworkReply::finished,this,[this,reply,inbox]{
            pending = false;
            auto status = reply->attribute(QNetworkRequest::HttpStatusCodeAttribute).toInt();
            auto data = QJsonDocument::fromJson(reply->readAll()).object();
            emit result(status == 200 && !data.isEmpty(),inbox,data.toVariantMap());
            reply->deleteLater();
        });
        return true;
    }
signals:
    void result(bool ok,bool inbox,QVariantMap data);
};
