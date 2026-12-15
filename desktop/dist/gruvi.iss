#ifndef Version
  #define Version "0.0.0"
#endif
#ifndef App
  #define App "..\app\build\compose\binaries\main-release\app\gruvi"
#endif
#ifndef Out
  #define Out "..\app\build\setup"
#endif
#define Guid "C1FBEF6E-22F6-493C-B846-87DC1CD965CC"

[Setup]
AppId={{{#Guid}}
AppName=gruvi
AppVersion={#Version}
AppVerName=gruvi {#Version}
AppPublisher=valb-mig
AppPublisherURL=https://github.com/valb-mig/gruvi
AppSupportURL=https://github.com/valb-mig/gruvi/issues
DefaultDirName={localappdata}\Programs\gruvi
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
DisableWelcomePage=yes
DisableDirPage=yes
DisableProgramGroupPage=yes
DisableReadyPage=yes
ShowLanguageDialog=no
CloseApplications=no
RestartApplications=no
WizardStyle=modern dark hidebevels
WizardBackColor=#000000
SetupIconFile=..\app\icon.ico
UninstallDisplayIcon={app}\gruvi.exe
UninstallDisplayName=gruvi
OutputDir={#Out}
OutputBaseFilename=gruvi-setup
Compression=lzma2/max
SolidCompression=yes

[Languages]
Name: "pt"; MessagesFile: "compiler:Languages\BrazilianPortuguese.isl"

[Files]
Source: "setup\*.png"; Flags: dontcopy
Source: "{#App}\runtime\*"; DestDir: "{app}\runtime"; Flags: ignoreversion recursesubdirs createallsubdirs; BeforeInstall: Say('Copiando o Java embutido')
Source: "{#App}\app\resources\libmpv-2.dll"; DestDir: "{app}\app\resources"; Flags: ignoreversion; BeforeInstall: Say('Copiando o player de áudio')
Source: "{#App}\*"; Excludes: "\runtime\*,\app\resources\libmpv-2.dll"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs; BeforeInstall: Say('Copiando o gruvi')
Source: "setup\*.png"; DestDir: "{app}\setup"; Flags: ignoreversion

[Icons]
Name: "{userprograms}\gruvi"; Filename: "{app}\gruvi.exe"; BeforeInstall: Say('Criando atalhos')
Name: "{userdesktop}\gruvi"; Filename: "{app}\gruvi.exe"

[Registry]
Root: HKCU; Subkey: "Software\Classes\gruvi"; ValueType: string; ValueData: "URL:gruvi"; Flags: uninsdeletekey; BeforeInstall: Say('Registrando os links gruvi://')
Root: HKCU; Subkey: "Software\Classes\gruvi"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""
Root: HKCU; Subkey: "Software\Classes\gruvi\DefaultIcon"; ValueType: string; ValueData: """{app}\gruvi.exe"",0"
Root: HKCU; Subkey: "Software\Classes\gruvi\shell\open\command"; ValueType: string; ValueData: """{app}\gruvi.exe"" ""%1"""

[Code]
const
  W = 540;
  H = 360;
  Ink = $EFF2F3;
  Sub = $888D8F;
  Faint = $565A5B;
  Track = $252727;
  Surface = $111212;
  Black = $000000;
  Frames = 31;
  Spins = 12;
  Click = $00F5;

var
  Art: String;
  Logo: TBitmapImage;
  LogoFrame, Turn: Integer;
  Timer: NativeUInt;
  Title, Note, Stop: TNewStaticText;
  Bar, Fill: TPanel;
  Boxes: array[0..2] of TPanel;
  Rows: array[0..2] of TNewStaticText;
  Ticks, Spinner: array[0..2] of TBitmapImage;
  Steps: TStringList;
  Open, Done: TBitmapButton;
  Toggle: TBitmapButton;
  Dialog: TSetupForm;
  Finished, Wipe, Removing, Installing, Agreed: Boolean;

function SetTimer(Wnd: HWND; Id: NativeUInt; Elapse: LongWord; Func: NativeInt): NativeUInt; external 'SetTimer@user32.dll stdcall';
function KillTimer(Wnd: HWND; Id: NativeUInt): Integer; external 'KillTimer@user32.dll stdcall';
function DwmSetWindowAttribute(Wnd: HWND; Attr: LongWord; var Value: Integer; Size: LongWord): Integer; external 'DwmSetWindowAttribute@dwmapi.dll stdcall delayload';

function Quiet: Boolean;
var
  I: Integer;
begin
  Result := False;
  for I := 1 to ParamCount do
    if CompareText(ParamStr(I), '/VERYSILENT') = 0 then
      Result := True;
end;

function Names: TArrayOfString;
begin
  Result := ['escrita.png', 'apagada.png', 'giro.png', 'visto.png', 'abrir.png', 'fechar.png', 'desinstalar.png', 'cancelar.png', 'chave.png', 'chave-on.png', 'pergunta.png', 'trilho.png', 'carga.png'];
end;

procedure Corner(F: TForm);
var
  V: Integer;
begin
  try
    V := 2;
    DwmSetWindowAttribute(F.Handle, 33, V, 4);
    V := Track;
    DwmSetWindowAttribute(F.Handle, 34, V, 4);
  except
  end;
end;

procedure Shape(F: TForm);
begin
  F.BorderStyle := bsNone;
  F.Color := Black;
  F.ClientWidth := ScaleX(W);
  F.ClientHeight := ScaleY(H);
end;

function Text(P: TWinControl; X, Y, Width, Size: Integer; Bold: Boolean; Color: TColor; Align: TAlignment; S: String): TNewStaticText;
begin
  Result := TNewStaticText.Create(P);
  Result.Parent := P;
  Result.AutoSize := False;
  Result.WordWrap := True;
  Result.Alignment := Align;
  Result.Color := Black;
  if Bold then
    Result.Font.Name := 'Segoe UI Semibold'
  else
    Result.Font.Name := 'Segoe UI';
  Result.Font.Size := Size;
  Result.Font.Color := Color;
  Result.SetBounds(ScaleX(X), ScaleY(Y), ScaleX(Width), ScaleY(40));
  Result.Caption := S;
  Result.AdjustHeight;
end;

function Clip(P: TWinControl; X, Y, Width, Height: Integer; Color: TColor): TPanel;
begin
  Result := TPanel.Create(P);
  Result.Parent := P;
  Result.BevelOuter := bvNone;
  Result.ParentBackground := False;
  Result.Color := Color;
  Result.Caption := '';
  Result.SetBounds(ScaleX(X), ScaleY(Y), ScaleX(Width), ScaleY(Height));
end;

function Picture(P: TWinControl; Name: String; X, Y, Width, Height: Integer; Back: TColor): TBitmapImage;
begin
  Result := TBitmapImage.Create(P);
  Result.Parent := P;
  Result.BackColor := Back;
  Result.Stretch := True;
  Result.PngImage.LoadFromFile(Art + Name);
  Result.SetBounds(ScaleX(X), ScaleY(Y), ScaleX(Width), ScaleY(Height));
end;

function Button(P: TWinControl; Name: String; X, Y, Width, Height: Integer; Back: TColor): TBitmapButton;
begin
  Result := TBitmapButton.Create(P);
  Result.Parent := P;
  Result.BackColor := Back;
  Result.Stretch := True;
  Result.Cursor := crHand;
  Result.PngImage.LoadFromFile(Art + Name);
  Result.SetBounds(ScaleX(X) - 2, ScaleY(Y) - 2, ScaleX(Width) + 4, ScaleY(Height) + 4);
end;

procedure Frame(F: TForm; Dim: Boolean);
var
  Box: TPanel;
begin
  Shape(F);
  Box := Clip(F, 238, 40, 64, 49, Black);
  if Dim then begin
    Logo := Picture(Box, 'apagada.png', 0, 0, 64, 49, Black);
    LogoFrame := Frames - 1;
  end else begin
    Logo := Picture(Box, 'escrita.png', 0, 0, 64 * Frames, 49, Black);
    LogoFrame := 0;
  end;
  Title := Text(F, 0, 107, W, 13, True, Ink, taCenter, '');
  Note := Text(F, 80, 133, 380, 10, False, Sub, taCenter, '');
  Text(F, 28, 326, 200, 9, False, Faint, taLeftJustify, 'gruvi {#Version}');
end;

procedure SetBar(Pos, Max: Integer);
begin
  if (Bar <> nil) and (Max > 0) then
    Fill.Width := Int64(Bar.Width) * Pos div Max;
end;

procedure Render;
var
  I, N, First, K: Integer;
  Live: Boolean;
begin
  N := Steps.Count;
  First := N - 3;
  if First < 0 then
    First := 0;
  for I := 0 to 2 do begin
    K := First + I;
    Rows[I].Visible := K < N;
    Boxes[I].Visible := K < N;
    if K < N then begin
      Live := (K = N - 1) and not Finished;
      Rows[I].Caption := Steps[K];
      if Live then
        Rows[I].Font.Color := Ink
      else
        Rows[I].Font.Color := Sub;
      Ticks[I].Visible := not Live;
      Spinner[I].Visible := Live;
    end;
  end;
end;

procedure Say(S: String);
begin
  if Steps = nil then
    exit;
  if (Steps.Count > 0) and (Steps[Steps.Count - 1] = S) then
    exit;
  Steps.Add(S);
  Render;
end;

procedure Tick(Wnd: HWND; Msg: LongWord; Id: NativeUInt; Time: LongWord);
var
  I: Integer;
begin
  if (Logo <> nil) and (LogoFrame < Frames - 1) then begin
    LogoFrame := LogoFrame + 1;
    Logo.Left := -ScaleX(64) * LogoFrame;
  end;
  Turn := (Turn + 1) mod (Spins * 2);
  for I := 0 to 2 do
    if Spinner[I] <> nil then
      Spinner[I].Left := -ScaleX(14) * (Turn div 2);
  if Installing and not Finished then
    SetBar(WizardForm.ProgressGauge.Position, WizardForm.ProgressGauge.Max);
  if Removing and (UninstallProgressForm <> nil) then
    SetBar(UninstallProgressForm.ProgressBar.Position, UninstallProgressForm.ProgressBar.Max);
end;

procedure Progress(F: TForm);
var
  I: Integer;
begin
  Bar := Clip(F, 120, 147, 300, 3, Track);
  Picture(Bar, 'trilho.png', 0, 0, 300, 3, Black);
  Fill := Clip(Bar, 0, 0, 0, 3, Ink);
  Picture(Fill, 'carga.png', 0, 0, 300, 3, Black);
  for I := 0 to 2 do begin
    Boxes[I] := Clip(F, 120, 168 + I * 24, 14, 14, Black);
    Ticks[I] := Picture(Boxes[I], 'visto.png', 0, 0, 14, 14, Black);
    Spinner[I] := Picture(Boxes[I], 'giro.png', 0, 0, 14 * Spins, 14, Black);
    Rows[I] := Text(F, 142, 166 + I * 24, 278, 10, False, Sub, taLeftJustify, '');
  end;
  Steps := TStringList.Create;
  Render;
end;

procedure Start;
begin
  Timer := SetTimer(0, 0, 40, CreateCallback(@Tick));
end;

procedure Halt;
begin
  if Timer <> 0 then
    KillTimer(0, Timer);
  Timer := 0;
end;

procedure Press(B: TButton);
begin
  PostMessage(B.Handle, Click, 0, 0);
end;

procedure StopClick(Sender: TObject);
begin
  Press(WizardForm.CancelButton);
end;

procedure DoneClick(Sender: TObject);
begin
  Press(WizardForm.NextButton);
end;

procedure OpenClick(Sender: TObject);
var
  Rc: Integer;
begin
  ExecAsOriginalUser(ExpandConstant('{app}\gruvi.exe'), '', '', SW_SHOWNORMAL, ewNoWait, Rc);
  DoneClick(Sender);
end;

procedure Hide;
begin
  WizardForm.NextButton.Top := ScaleY(H) + 100;
  WizardForm.BackButton.Top := ScaleY(H) + 100;
  WizardForm.CancelButton.Top := ScaleY(H) + 100;
end;

procedure InitializeWizard;
var
  I: Integer;
  All: TArrayOfString;
begin
  Art := ExpandConstant('{tmp}\');
  All := Names;
  for I := 0 to GetArrayLength(All) - 1 do
    ExtractTemporaryFile(All[I]);
  Frame(WizardForm, False);
  WizardForm.OuterNotebook.Visible := False;
  Hide;
  Title.Caption := 'Instalando o gruvi';
  Progress(WizardForm);
  Stop := Text(WizardForm, 412, 326, 100, 10, False, Sub, taRightJustify, 'Cancelar');
  Stop.Cursor := crHand;
  Stop.OnClick := @StopClick;
  Open := Button(WizardForm, 'abrir.png', 161, 171, 126, 40, Black);
  Open.OnClick := @OpenClick;
  Open.Visible := False;
  Done := Button(WizardForm, 'fechar.png', 295, 171, 83, 40, Black);
  Done.OnClick := @DoneClick;
  Done.Visible := False;
  Say('Preparando a instalação');
  Installing := True;
  Start;
end;

procedure Finish;
var
  I: Integer;
begin
  Finished := True;
  SetBar(1, 1);
  Bar.Visible := False;
  Stop.Visible := False;
  for I := 0 to 2 do begin
    Rows[I].Visible := False;
    Boxes[I].Visible := False;
  end;
  Title.Caption := 'Pronto';
  Note.Caption := 'O gruvi ficou no menu Iniciar e na área de trabalho.';
  Note.AdjustHeight;
  Open.Visible := True;
  Done.Visible := True;
end;

procedure CurPageChanged(CurPageID: Integer);
begin
  Hide;
  Corner(WizardForm);
  if CurPageID = wpReady then
    Press(WizardForm.NextButton);
  if CurPageID = wpFinished then
    Finish;
end;

function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  Rc: Integer;
  Exe: String;
begin
  Result := '';
  Exe := ExpandConstant('{app}\gruvi.exe');
  if FileExists(Exe) then begin
    Say('Fechando o gruvi');
    Exec(Exe, '--quit', '', SW_HIDE, ewWaitUntilTerminated, Rc);
  end;
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssPostInstall then
    RegWriteStringValue(HKCU, 'Software\Microsoft\Windows\CurrentVersion\Uninstall\{' + '{#Guid}' + '}_is1', 'UninstallString', '"' + ExpandConstant('{uninstallexe}') + '" /SILENT');
end;

procedure DeinitializeSetup;
begin
  Halt;
end;

procedure ToggleClick(Sender: TObject);
begin
  Wipe := not Wipe;
  if Wipe then
    Toggle.PngImage.LoadFromFile(Art + 'chave-on.png')
  else
    Toggle.PngImage.LoadFromFile(Art + 'chave.png');
  Toggle.Invalidate;
end;

procedure YesClick(Sender: TObject);
begin
  Agreed := True;
  Dialog.Close;
end;

procedure NoClick(Sender: TObject);
begin
  Agreed := False;
  Dialog.Close;
end;

function Confirm: Boolean;
var
  F: TSetupForm;
  Ask: TNewStaticText;
begin
  F := CreateCustomForm(W, H, True, True);
  Dialog := F;
  Frame(F, True);
  Title.Caption := 'Desinstalar o gruvi?';
  Note.Caption := 'O app sai do computador. Seu histórico, os downloads e o cache ficam guardados, a não ser que você marque abaixo.';
  Note.AdjustHeight;
  Picture(F, 'pergunta.png', 60, 187, 420, 46, Black);
  Ask := Text(F, 74, 201, 330, 10, False, Ink, taLeftJustify, 'Apagar também histórico, downloads e cache');
  Ask.Color := Surface;
  Toggle := Button(F, 'chave.png', 426, 198, 40, 24, Surface);
  Toggle.OnClick := @ToggleClick;
  Button(F, 'desinstalar.png', 159, 253, 117, 40, Black).OnClick := @YesClick;
  Button(F, 'cancelar.png', 284, 253, 97, 40, Black).OnClick := @NoClick;
  F.Position := poScreenCenter;
  Corner(F);
  Agreed := False;
  F.ShowModal;
  Result := Agreed;
  F.Free;
end;

function InitializeUninstall: Boolean;
var
  I: Integer;
  All: TArrayOfString;
begin
  Result := True;
  if Quiet then
    exit;
  Art := AddBackslash(GetTempDir) + 'gruvi-setup\';
  ForceDirectories(Art);
  All := Names;
  for I := 0 to GetArrayLength(All) - 1 do
    FileCopy(ExpandConstant('{app}\setup\') + All[I], Art + All[I], False);
  Result := Confirm;
end;

procedure InitializeUninstallProgressForm;
begin
  if Quiet then
    exit;
  Frame(UninstallProgressForm, True);
  UninstallProgressForm.OuterNotebook.Visible := False;
  UninstallProgressForm.CancelButton.Top := ScaleY(H) + 100;
  Title.Caption := 'Desinstalando o gruvi';
  Progress(UninstallProgressForm);
  Removing := True;
  Corner(UninstallProgressForm);
  Start;
end;

procedure Farewell;
var
  F: TSetupForm;
begin
  F := CreateCustomForm(W, H, True, True);
  Dialog := F;
  Frame(F, True);
  Title.Caption := 'O gruvi foi removido';
  if Wipe then
    Note.Caption := 'Seu histórico, os downloads e o cache também foram apagados.'
  else
    Note.Caption := 'Seu histórico, os downloads e o cache continuam no computador, para quando você voltar.';
  Note.AdjustHeight;
  Button(F, 'fechar.png', 228, 181, 83, 40, Black).OnClick := @YesClick;
  F.Position := poScreenCenter;
  Corner(F);
  F.ShowModal;
  F.Free;
end;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
var
  Rc: Integer;
begin
  if CurUninstallStep = usUninstall then begin
    Say('Fechando o gruvi');
    Exec(ExpandConstant('{app}\gruvi.exe'), '--quit', '', SW_HIDE, ewWaitUntilTerminated, Rc);
    Say('Removendo o app, os atalhos e os links gruvi://');
  end;
  if CurUninstallStep = usPostUninstall then begin
    Removing := False;
    Halt;
    if Wipe then begin
      DelTree(ExpandConstant('{userappdata}\gruvi'), True, True, True);
      DelTree(ExpandConstant('{localappdata}\gruvi'), True, True, True);
    end;
    if not Quiet then
      Farewell;
  end;
end;

procedure DeinitializeUninstall;
begin
  Halt;
  if Art <> '' then
    DelTree(Art, True, True, True);
end;
