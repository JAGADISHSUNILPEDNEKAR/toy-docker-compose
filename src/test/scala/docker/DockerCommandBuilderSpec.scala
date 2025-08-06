package com.toydocker.docker

import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers
import com.toydocker.config.ServiceConfig

class DockerCommandBuilderSpec extends AnyFlatSpec with Matchers {
  
  "DockerCommandBuilder" should "build basic run command" in {
    val service = ServiceConfig(image = "nginx:alpine")
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("web", service)
    
    command should include("docker run")
    command should include("-d")
    command should include("--name toy-compose-web")
    command should include("nginx:alpine")
    command should include("--label toy.compose.managed=true")
    command should include("--label toy.compose.service=web")
  }
  
  "DockerCommandBuilder" should "include port mappings" in {
    val service = ServiceConfig(
      image = "nginx:alpine",
      ports = Some(List("8080:80", "8443:443"))
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("web", service)
    
    command should include("-p 8080:80")
    command should include("-p 8443:443")
  }
  
  "DockerCommandBuilder" should "include volume mappings" in {
    val service = ServiceConfig(
      image = "postgres:alpine",
      volumes = Some(List(
        "/data/postgres:/var/lib/postgresql/data",
        "dbbackup:/backup:ro"
      ))
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("db", service)
    
    command should include("-v /data/postgres:/var/lib/postgresql/data")
    command should include("-v dbbackup:/backup:ro")
  }
  
  "DockerCommandBuilder" should "include environment variables" in {
    val service = ServiceConfig(
      image = "myapp:latest",
      environment = Some(List(
        "NODE_ENV=production",
        "PORT=3000",
        "DATABASE_URL=postgres://localhost/mydb"
      ))
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("app", service)
    
    command should include("-e NODE_ENV=production")
    command should include("-e PORT=3000")
    command should include("-e DATABASE_URL")
  }
  
  "DockerCommandBuilder" should "include restart policy" in {
    val service = ServiceConfig(
      image = "nginx:alpine",
      restart = Some("always")
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("web", service)
    
    command should include("--restart always")
  }
  
  "DockerCommandBuilder" should "include custom container name" in {
    val service = ServiceConfig(
      image = "nginx:alpine",
      containerName = Some("my-custom-web")
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("web", service)
    
    command should include("--name my-custom-web")
    command should not include("toy-compose-web")
  }
  
  "DockerCommandBuilder" should "include hostname" in {
    val service = ServiceConfig(
      image = "nginx:alpine",
      hostname = Some("webserver")
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("web", service)
    
    command should include("--hostname webserver")
  }
  
  "DockerCommandBuilder" should "include user" in {
    val service = ServiceConfig(
      image = "nginx:alpine",
      user = Some("1000:1000")
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("web", service)
    
    command should include("--user 1000:1000")
  }
  
  "DockerCommandBuilder" should "include working directory" in {
    val service = ServiceConfig(
      image = "node:alpine",
      workingDir = Some("/app")
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("app", service)
    
    command should include("--workdir /app")
  }
  
  "DockerCommandBuilder" should "include command override" in {
    val service = ServiceConfig(
      image = "node:alpine",
      command = Some("npm run dev")
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("app", service)
    
    command should endWith("node:alpine npm run dev")
  }
  
  "DockerCommandBuilder" should "include labels" in {
    val service = ServiceConfig(
      image = "nginx:alpine",
      labels = Some(Map(
        "com.example.version" -> "1.0",
        "com.example.description" -> "Web Server"
      ))
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("web", service)
    
    command should include("--label com.example.version=1.0")
    command should include("--label com.example.description=Web Server")
  }
  
  "DockerCommandBuilder" should "build stop command" in {
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildStopCommand("web")
    
    command shouldBe "docker stop toy-compose-web && docker rm toy-compose-web"
  }
  
  "DockerCommandBuilder" should "build ps command" in {
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildPsCommand()
    
    command shouldBe "docker ps --filter label=toy.compose.managed=true"
  }
  
  "DockerCommandBuilder" should "build logs command" in {
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildLogsCommand("web", follow = false)
    command shouldBe "docker logs toy-compose-web"
    
    val followCommand = builder.buildLogsCommand("web", follow = true)
    followCommand shouldBe "docker logs -f toy-compose-web"
  }
  
  "DockerCommandBuilder" should "escape shell values in environment variables" in {
    val service = ServiceConfig(
      image = "myapp:latest",
      environment = Some(List(
        "MESSAGE=Hello World",
        "PATH=/usr/bin:$PATH",
        "QUOTE=It's \"working\""
      ))
    )
    val builder = new DockerCommandBuilder()
    
    val command = builder.buildRunCommand("app", service)
    
    // Values with spaces or special characters should be quoted
    command should include("-e MESSAGE=\"Hello World\"")
    command should include("-e PATH=\"/usr/bin:\\$PATH\"")
    command should include("-e QUOTE=\"It's \\\"working\\\"\"")
  }
}