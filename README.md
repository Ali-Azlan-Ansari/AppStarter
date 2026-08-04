cmd needed for running redis server: "winget install -e --id Memurai.MemuraiDeveloper"
swagger link : http://localhost:8080/swagger-ui/index.html
cmd for deleting redis keys : redis-cli KEYS "rl:*" | ForEach-Object { redis-cli DEL $_ }
