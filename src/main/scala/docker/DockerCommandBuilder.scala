package com.toydocker.docker

import com.toydocker.config.{ServiceConfig, ConfigParsers}
import com.toydocker.utils.Logger

class DockerCommandBuilder {
  private val logger = new Logger("DockerCommandBuilder")
  
  def buildRunCommand(serviceName: String, service: ServiceConfig): String = {
    val parts = collection.mutable.ListBuffer[String]()
    
    // Base command
    parts += "docker"
    parts += "run"
    parts += "-d" // Detached mode
    
    // Container name
    val containerName = service.containerName.getOrElse(s"toy-compose-$serviceName")
    parts += "--name"
    parts += containerName
    
    // Restart policy
    service.restart.foreach { policy =>
      parts += "--restart"
      parts += policy
    }
    
    // Hostname
    service.hostname.foreach { hostname =>
      parts += "--hostname"
      parts += hostname
    }
    
    // User
    service.user.foreach { user =>
      parts += "--user"
      parts += user
    }
    
    // Working directory
    service.workingDir.foreach { dir =>
      parts += "--workdir"
      parts += dir
    }
    
    // Port mappings
    service.ports.foreach { ports =>
      ports.foreach { portStr =>
        ConfigParsers.parsePort(portStr) match {
          case Right(port) =>
            parts += "-p"
            parts += s"${port.hostPort}:${port.containerPort}"
          case Left(error) =>
            logger.warn(s"Skipping invalid port mapping: $error")
        }
      }
    }
    
    // Volume mappings
    service.volumes.foreach { volumes =>
      volumes.foreach { volumeStr =>
        ConfigParsers.parseVolume(volumeStr) match {
          case Right(volume) =>
            parts += "-v"
            parts += s"${volume.hostPath}:${volume.containerPath}"
            if (volume.mode != "rw") {
              // The mode is already included in the volume string if not "rw"
              parts.remove(parts.length - 1)
              parts += s"${volume.hostPath}:${volume.containerPath}:${volume.mode}"
            }
          case Left(error) =>
            logger.warn(s"Skipping invalid volume mapping: $error")
        }
      }
    }
    
    // Environment variables
    service.environment.foreach { envs =>
      envs.foreach { envStr =>
        ConfigParsers.parseEnv(envStr) match {
          case Right(env) =>
            parts += "-e"
            if (env.value.isEmpty) {
              // Pass through from host environment
              parts += env.name
            } else {
              parts += s"${env.name}=${escapeShellValue(env.value)}"
            }
          case Left(error) =>
            logger.warn(s"Skipping invalid environment variable: $error")
        }
      }
    }
    
    // Labels
    service.labels.foreach { labels =>
      labels.foreach { case (key, value) =>
        parts += "--label"
        parts += s"$key=$value"
      }
    }
    
    // Add a label to identify this as managed by toy-compose
    parts += "--label"
    parts += "toy.compose.managed=true"
    parts += "--label"
    parts += s"toy.compose.service=$serviceName"
    
    // Image (must be last before command)
    parts += service.image
    
    // Optional command override
    service.command.foreach { cmd =>
      // Split the command properly (simple split, not shell-aware)
      parts ++= cmd.split("\\s+")
    }
    
    parts.mkString(" ")
  }
  
  def buildStopCommand(serviceName: String): String = {
    val containerName = s"toy-compose-$serviceName"
    s"docker stop $containerName && docker rm $containerName"
  }
  
  def buildPsCommand(): String = {
    "docker ps --filter label=toy.compose.managed=true"
  }
  
  def buildLogsCommand(serviceName: String, follow: Boolean = false): String = {
    val containerName = s"toy-compose-$serviceName"
    if (follow) {
      s"docker logs -f $containerName"
    } else {
      s"docker logs $containerName"
    }
  }
  
  private def escapeShellValue(value: String): String = {
    // Basic shell escaping - in production, use a proper library
    if (value.contains(" ") || value.contains("\"") || value.contains("'") || value.contains("$")) {
      "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
    } else {
      value
    }
  }
}