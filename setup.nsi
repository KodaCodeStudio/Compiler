Unicode true
!include MUI2.nsh
Name "MiD Client"
OutFile "MiDClient-Setup.exe"
RequestExecutionLevel user
InstallDir "$LOCALAPPDATA\Programs\MiD Client"
!define MUI_ICON "assets\installer-icon.ico"
!define MUI_UNICON "assets\app-icon.ico"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"
Section
 SetOutPath "$INSTDIR"
 File /r "dist\*"
 WriteUninstaller "$INSTDIR\Uninstall.exe"
 CreateShortcut "$SMPROGRAMS\MiD Client.lnk" "$INSTDIR\MiDClient.exe"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\MiDClient" "DisplayName" "MiD Client"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\MiDClient" "UninstallString" '$\"$INSTDIR\Uninstall.exe$\"'
SectionEnd
Section "Uninstall"
 Delete "$SMPROGRAMS\MiD Client.lnk"
 DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\MiDClient"
 !include "uninstall-files.nsh"
 Delete "$INSTDIR\Uninstall.exe"
 RMDir "$INSTDIR"
SectionEnd
