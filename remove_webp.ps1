Get-ChildItem "C:\Users\91700\Desktop\StatusSaver\app\src\main\res" -Recurse -Include "*.webp" | ForEach-Object {
    Write-Host "Deleting: $($_.FullName)"
    Remove-Item $_.FullName -Force
}
Write-Host "All .webp icons removed!"
