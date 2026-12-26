$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory dist -Force | Out-Null
Copy-Item build/MiDClient.exe dist/
windeployqt --release --no-compiler-runtime --qmldir . dist/MiDClient.exe
if ($LASTEXITCODE) { throw 'Qt deployment failed' }
# MiD uses only SQLite. Other SQL plugins require external database clients.
Get-ChildItem dist/sqldrivers -Filter '*.dll' | Where-Object Name -ne 'qsqlite.dll' | Remove-Item
# Install the x64 redistributable CRT beside the executable for per-user installs.
$crt = Get-ChildItem -Path (Join-Path $env:VCToolsRedistDir 'x64/Microsoft.VC*.CRT') -Directory |
    Sort-Object Name -Descending | Select-Object -First 1
if (!$crt) { throw 'MSVC x64 redistributable CRT missing' }
Copy-Item "$($crt.FullName)/*.dll" dist/ -Force
foreach ($dll in 'msvcp140','msvcp140_1','msvcp140_2','vcruntime140','vcruntime140_1','concrt140',
                  'platforms/qwindows','sqldrivers/qsqlite','tls/qschannelbackend','Qt6Quick','Qt6Network') {
    if (!(Test-Path "dist/$dll.dll" -PathType Leaf)) { throw "Missing $dll.dll" }
}
Copy-Item NOTICE.md dist/
$root = (Resolve-Path dist).Path
$lines = Get-ChildItem dist -Recurse -File | ForEach-Object { 'Delete "$INSTDIR\' + $_.FullName.Substring($root.Length+1) + '"' }
$lines += Get-ChildItem dist -Recurse -Directory | Sort-Object FullName -Descending | ForEach-Object { 'RMDir "$INSTDIR\' + $_.FullName.Substring($root.Length+1) + '"' }
$lines | Set-Content uninstall-files.nsh -Encoding utf8BOM
Compress-Archive dist/* MiDClient-Portable.zip -Force
& "${env:ProgramFiles(x86)}\NSIS\makensis.exe" setup.nsi
if ($LASTEXITCODE) { throw 'NSIS failed' }
