$totalMoves = 0
$totalTime = 0
$maxTime = 0
$totalDepth = 0
$maxDepth = 0
$crashes = 0
$results = @()

for ($i = 1; $i -le 5; $i++) {
    Write-Host "Game $i"
    $output = & "C:\jdk\jdk-17.0.12+7\bin\java.exe" -jar target\chessbot.jar selfplay 10000 2>&1
    if ($LASTEXITCODE -ne 0) {
        $crashes++
    }
    
    foreach ($line in $output) {
        if ($line -match "Game over: (.*)") {
            $results += $matches[1]
        }
        if ($line -match "Depth:\s+(\d+)\s+Time:\s+(\d+)") {
            $depth = [int]$matches[1]
            $time = [int]$matches[2]
            
            $totalMoves++
            $totalTime += $time
            $totalDepth += $depth
            
            if ($time -gt $maxTime) { $maxTime = $time }
            if ($depth -gt $maxDepth) { $maxDepth = $depth }
        }
    }
}

Write-Host "Results: $($results -join ', ')"
Write-Host "Avg Time: $([math]::Round($totalTime / $totalMoves, 2)) ms"
Write-Host "Max Time: $maxTime ms"
Write-Host "Avg Depth: $([math]::Round($totalDepth / $totalMoves, 2))"
Write-Host "Max Depth: $maxDepth"
Write-Host "Crashes: $crashes"
