param([string]$Jdk=$env:JAVA_HOME,[string]$Tools="$PSScriptRoot\..\android-15",[string]$Platform="$PSScriptRoot\..\android-35")
$ErrorActionPreference='Continue'
Set-Location $PSScriptRoot
$env:Path="$Jdk\bin;$env:Path"
function CheckExit { if($LASTEXITCODE -ne 0){throw "Build failed $LASTEXITCODE"} }
$jar="$Platform\android.jar"
$dir="build-"+[Guid]::NewGuid().ToString('N').Substring(0,6)
New-Item -Type Directory "$dir/classes" -Force | Out-Null
javac.exe -source 8 -target 8 -encoding UTF-8 -cp $jar -d "$dir/classes" Book.java Pricing.java Profit.java Pulse.java Radar.java Upc.java Market.java Analysis.java Plot.java Flow.java Review.java Compare.java Vault.java Archive.java Spec.java Tasks.java Goods.java Mine.java Catalog.java Shade.java ListRun.java Panel.java Batch.java Main.java Reader.java Core.java Sample.java ListUi.java MineUi.java AnalysisUi.java RadarUi.java ProfitUi.java Help.java
CheckExit
$classes=(Get-ChildItem "$dir/classes" -Recurse -Filter *.class).FullName
java.exe -cp "$Tools/lib/d8.jar" com.android.tools.r8.D8 --min-api 28 --lib $jar --output $dir $classes
CheckExit
& "$Tools/aapt.exe" package -f -M AndroidManifest.xml -S res -A assets -I $jar -F "$dir/base.apk"
CheckExit
Push-Location $dir
& "$Tools/aapt.exe" add base.apk classes.dex
CheckExit
& "$Tools/zipalign.exe" -f 4 base.apk aligned.apk
CheckExit
Pop-Location
if(!(Test-Path ../debug.jks)){keytool.exe -genkeypair -keystore ../debug.jks -storepass android -keypass android -alias debug -keyalg RSA -validity 3650 -dname CN=ShopCheck
CheckExit}
java.exe -jar "$Tools/lib/apksigner.jar" sign --ks ../debug.jks --ks-pass pass:android --out ../ShopCheck.apk "$dir/aligned.apk"
CheckExit
java.exe -jar "$Tools/lib/apksigner.jar" verify --verbose ../ShopCheck.apk
CheckExit












