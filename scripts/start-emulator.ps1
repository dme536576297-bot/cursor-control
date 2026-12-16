# Start the Cursor Control x86_64 AVD.
# Hardware acceleration (WHPX) is required for a normal boot.
# On hosts without virtualization, set ANDROID_I_WANT_MY_TCG=yes and pass -Software.

param(
    [switch]$Software,
    [switch]$Headless
)

$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:Path = "$sdk\emulator;$sdk\platform-tools;$env:Path"

$emuArgs = @(
    "-avd", "CursorControlX86",
    "-no-snapshot",
    "-no-audio",
    "-gpu", "swiftshader_indirect"
)
if ($Headless) { $emuArgs += "-no-window" }
if ($Software) {
    $env:ANDROID_I_WANT_MY_TCG = "yes"
    $emuArgs = @("-accel", "off") + $emuArgs
}

& "$sdk\emulator\emulator.exe" @emuArgs
