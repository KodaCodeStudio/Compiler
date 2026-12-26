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
!define MUI_FINISHPAGE_RUN "$INSTDIR\MiDClient.exe"
!define MUI_FINISHPAGE_RUN_TEXT "Launch MiD Client"
!define MUI_FINISHPAGE_SHOWREADME
!define MUI_FINISHPAGE_SHOWREADME_TEXT "Create desktop shortcut"
!define MUI_FINISHPAGE_SHOWREADME_FUNCTION CreateDesktopShortcut
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"
Function CreateDesktopShortcut
 SetOutPath "$INSTDIR"
 CreateShortcut "$DESKTOP\MiD Client.lnk" "$INSTDIR\MiDClient.exe"
FunctionEnd
Section
 SetOutPath "$INSTDIR"
 ; Remove unused files from the previous deployment when upgrading.
 Delete "$INSTDIR\sqldrivers\qsqlmimer.dll"
 Delete "$INSTDIR\sqldrivers\qsqlpsql.dll"
 Delete "$INSTDIR\sqldrivers\qsqlodbc.dll"
 Delete "$INSTDIR\vc_redist.x64.exe"
 File /r "dist\*"
 WriteUninstaller "$INSTDIR\Uninstall.exe"
 CreateShortcut "$SMPROGRAMS\MiD Client.lnk" "$INSTDIR\MiDClient.exe"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\MiDClient" "DisplayName" "MiD Client"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\MiDClient" "UninstallString" '$\"$INSTDIR\Uninstall.exe$\"'
SectionEnd
Section "Uninstall"
 Delete "$DESKTOP\MiD Client.lnk"
 Delete "$SMPROGRAMS\MiD Client.lnk"
 DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\MiDClient"
 !include "uninstall-files.nsh"
 Delete "$INSTDIR\Uninstall.exe"
 RMDir "$INSTDIR"
SectionEnd
