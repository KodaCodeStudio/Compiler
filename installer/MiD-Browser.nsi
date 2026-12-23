!include "MUI2.nsh"
!include "LogicLib.nsh"

Unicode true
Name "MiD Browser"
Caption "MiD Browser Setup"
OutFile "..\dist\MiD-Browser-Setup.exe"
InstallDir "$PROGRAMFILES64\MiD Browser"
InstallDirRegKey HKLM "Software\MiD Browser" "InstallLocation"
RequestExecutionLevel admin
SetCompressor /SOLID lzma
ShowInstDetails show
ShowUninstDetails show

!define PRODUCT_NAME "MiD Browser"
!define PRODUCT_VERSION "0.1.0"
!define UNINSTALL_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\MiD Browser"

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"

Function .onInit
  SetRegView 64
FunctionEnd

Function un.onInit
  SetRegView 64
FunctionEnd

Section "Install MiD Browser"
  SetShellVarContext all

  ; Wry uses Microsoft Edge WebView2. The bundled bootstrapper installs it
  ; silently when it is missing, and automatically selects the OS architecture.
  SetOutPath "$PLUGINSDIR"
  File "..\dist\MicrosoftEdgeWebView2Setup.exe"
  ExecWait '"$PLUGINSDIR\MicrosoftEdgeWebView2Setup.exe" /silent /install' $0
  ${If} $0 != 0
  ${AndIf} $0 != 3010
    MessageBox MB_ICONSTOP|MB_OK "Microsoft Edge WebView2 Runtime setup failed (exit code $0). Check your internet connection and run this setup again."
    Abort
  ${EndIf}

  SetOutPath "$INSTDIR"
  File "..\dist\MiD-Browser.exe"
  WriteUninstaller "$INSTDIR\Uninstall.exe"

  CreateDirectory "$SMPROGRAMS\MiD Browser"
  CreateShortcut "$SMPROGRAMS\MiD Browser\MiD Browser.lnk" "$INSTDIR\MiD-Browser.exe"
  CreateShortcut "$DESKTOP\MiD Browser.lnk" "$INSTDIR\MiD-Browser.exe"

  WriteRegStr HKLM "Software\MiD Browser" "InstallLocation" "$INSTDIR"
  WriteRegStr HKLM "${UNINSTALL_KEY}" "DisplayName" "${PRODUCT_NAME}"
  WriteRegStr HKLM "${UNINSTALL_KEY}" "DisplayVersion" "${PRODUCT_VERSION}"
  WriteRegStr HKLM "${UNINSTALL_KEY}" "Publisher" "KodaCodeStudio"
  WriteRegStr HKLM "${UNINSTALL_KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKLM "${UNINSTALL_KEY}" "UninstallString" '$\"$INSTDIR\Uninstall.exe$\"'
  WriteRegDWORD HKLM "${UNINSTALL_KEY}" "NoModify" 1
  WriteRegDWORD HKLM "${UNINSTALL_KEY}" "NoRepair" 1
SectionEnd

Section "Uninstall"
  SetShellVarContext all
  Delete "$DESKTOP\MiD Browser.lnk"
  Delete "$SMPROGRAMS\MiD Browser\MiD Browser.lnk"
  RMDir "$SMPROGRAMS\MiD Browser"
  Delete "$INSTDIR\MiD-Browser.exe"
  Delete "$INSTDIR\Uninstall.exe"
  RMDir "$INSTDIR"
  DeleteRegKey HKLM "${UNINSTALL_KEY}"
  DeleteRegKey HKLM "Software\MiD Browser"
SectionEnd
