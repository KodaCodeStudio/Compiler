# MiD secure API

This small Node.js service keeps publisher credentials away from the public desktop client.
It is designed for a private environment-variable deployment (for example, Railway).

## Required private environment values

- `CURSEFORGE_API_KEY`: a real CurseForge Core API key. Keep it private on the host.
- `ELY_BY_CLIENT_ID`: the Ely.by application ID.
- `ELY_BY_CLIENT_SECRET`: the Ely.by application secret. This must stay on the server.
- `ELY_BY_REDIRECT_URI`: must exactly match the Ely.by application's registered redirect URI and the desktop build setting `MID_ELY_REDIRECT_URI`.
- `PORT`: hosting platform's assigned port (default 8080).

No credentials belong in this folder, the source repository, the desktop binary, or the user settings.

## Routes

- `GET /health`
- `GET /api/curseforge/search`
- `GET /api/curseforge/mods/:modId/files`
- `GET /api/curseforge/files/:fileId/download`
- `POST /api/auth/ely/exchange`
- `POST /api/auth/ely/refresh`

The CurseForge download endpoint proxies the file so its API key is not forwarded to the desktop app. Ely.by authorization codes are exchanged server-side; the desktop stores the player's own tokens in Windows Credential Manager.

## Run

```sh
npm start
```

Set values from `.env.example` in your hosting provider's private environment settings. Never commit a real `.env` file.
