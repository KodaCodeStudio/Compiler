$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory dist -Force | Out-Null
Copy-Item build/MiDClient.exe dist/
windeployqt --release --compiler-runtime --qmldir . dist/MiDClient.exe
if ($LASTEXITCODE) { throw 'Qt deployment failed' }
if (!(Test-Path dist/sqldrivers/qsqlite.dll)) { throw 'SQLite driver missing' }
Copy-Item NOTICE.md dist/
$root = (Resolve-Path dist).Path
$lines = Get-ChildItem dist -Recurse -File | ForEach-Object { 'Delete "$INSTDIR\' + $_.FullName.Substring($root.Length+1) + '"' }
$lines += Get-ChildItem dist -Recurse -Directory | Sort-Object FullName -Descending | ForEach-Object { 'RMDir "$INSTDIR\' + $_.FullName.Substring($root.Length+1) + '"' }
$lines | Set-Content uninstall-files.nsh -Encoding utf8BOM
Compress-Archive dist/* MiDClient-Portable.zip -Force
& "${env:ProgramFiles(x86)}\NSIS\makensis.exe" setup.nsi
if ($LASTEXITCODE) { throw 'NSIS failed' }
