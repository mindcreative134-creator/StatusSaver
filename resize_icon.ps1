Add-Type -AssemblyName System.Drawing

$srcPath = "C:\Users\91700\.gemini\antigravity\brain\f4fd2308-28f4-42ef-95a3-8b25dc4f73c9\icon_option_3_1777822507977.png"
$resBase = "C:\Users\91700\Desktop\StatusSaver\app\src\main\res"

$folders = @("mipmap-mdpi","mipmap-hdpi","mipmap-xhdpi","mipmap-xxhdpi","mipmap-xxxhdpi")
$px      = @(48, 72, 96, 144, 192)

$src = [System.Drawing.Image]::FromFile($srcPath)

for ($i = 0; $i -lt $folders.Length; $i++) {
    $size    = $px[$i]
    $folder  = $folders[$i]
    $destDir = Join-Path $resBase $folder
    if (-not (Test-Path $destDir)) { New-Item -ItemType Directory -Path $destDir | Out-Null }

    $bmp = New-Object System.Drawing.Bitmap($size, $size)
    $g   = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.DrawImage($src, 0, 0, $size, $size)
    $g.Dispose()

    # Save as ic_launcher.png AND ic_launcher_round.png (Android needs both)
    $p1 = Join-Path $destDir "ic_launcher.png"
    $p2 = Join-Path $destDir "ic_launcher_round.png"
    $bmp.Save($p1, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Save($p2, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    Write-Host "Saved ${size}x${size} -> $destDir"
}

# Also copy ic_logo.png to drawable (used in TopAppBar)
$drawableDir = Join-Path $resBase "drawable"
$logo96 = New-Object System.Drawing.Bitmap(96, 96)
$gLogo  = [System.Drawing.Graphics]::FromImage($logo96)
$gLogo.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$gLogo.DrawImage($src, 0, 0, 96, 96)
$gLogo.Dispose()
$logo96.Save((Join-Path $drawableDir "ic_logo.png"), [System.Drawing.Imaging.ImageFormat]::Png)
$logo96.Dispose()

# 512x512 for Play Store
$bmp512 = New-Object System.Drawing.Bitmap(512, 512)
$g512   = [System.Drawing.Graphics]::FromImage($bmp512)
$g512.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g512.DrawImage($src, 0, 0, 512, 512)
$g512.Dispose()
$bmp512.Save("C:\Users\91700\Desktop\StatusSaver\playstore_icon_512.png", [System.Drawing.Imaging.ImageFormat]::Png)
$bmp512.Dispose()

$src.Dispose()
Write-Host "ALL DONE! Icons saved successfully."
