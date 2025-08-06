package com.toydocker.config

/**
 * Root configuration containing all services
 */
case class ComposeConfig(
  version: Option[String] = None,
  services: Map[String, ServiceConfig]
)

/**
 * Configuration for a single service/container
 */
case class ServiceConfig(
  image: String,
  ports: Option[List[String]] = None,
  volumes: Option[List[String]] = None,
  environment: Option[List[String]] = None,
  command: Option[String] = None,
  restart: Option[String] = None,
  dependsOn: Option[List[String]] = None,
  workingDir: Option[String] = None,
  user: Option[String] = None,
  hostname: Option[String] = None,
  containerName: Option[String] = None,
  labels: Option[Map[String, String]] = None
)

/**
 * Port mapping representation
 */
case class PortMapping(
  hostPort: Int,
  containerPort: Int,
  protocol: String = "tcp"
) {
  override def toString: String = s"$hostPort:$containerPort/$protocol"
}

/**
 * Volume mapping representation
 */
case class VolumeMapping(
  hostPath: String,
  containerPath: String,
  mode: String = "rw"
) {
  override def toString: String = 
    if (mode == "rw") s"$hostPath:$containerPath"
    else s"$hostPath:$containerPath:$mode"
}

/**
 * Environment variable representation
 */
case class EnvVar(
  name: String,
  value: String
) {
  override def toString: String = s"$name=$value"
}

/**
 * Validation result types
 */
sealed trait ValidationResult
case object Valid extends ValidationResult
case class Invalid(errors: List[String]) extends ValidationResult

/**
 * Helper object for parsing mappings
 */
object ConfigParsers {
  
  def parsePort(portStr: String): Either[String, PortMapping] = {
    val parts = portStr.split(":")
    parts.length match {
      case 2 =>
        for {
          hostPort <- parseIntSafe(parts(0), s"Invalid host port: ${parts(0)}")
          containerPort <- parseIntSafe(parts(1), s"Invalid container port: ${parts(1)}")
        } yield PortMapping(hostPort, containerPort)
      case 1 =>
        parseIntSafe(parts(0), s"Invalid port: ${parts(0)}").map { port =>
          PortMapping(port, port)
        }
      case _ =>
        Left(s"Invalid port mapping format: $portStr")
    }
  }
  
  def parseVolume(volumeStr: String): Either[String, VolumeMapping] = {
    val parts = volumeStr.split(":")
    parts.length match {
      case 2 =>
        Right(VolumeMapping(parts(0), parts(1)))
      case 3 =>
        Right(VolumeMapping(parts(0), parts(1), parts(2)))
      case 1 =>
        // Named volume or anonymous volume
        Right(VolumeMapping(volumeStr, volumeStr))
      case _ =>
        Left(s"Invalid volume mapping format: $volumeStr")
    }
  }
  
  def parseEnv(envStr: String): Either[String, EnvVar] = {
    val parts = envStr.split("=", 2)
    if (parts.length == 2) {
      Right(EnvVar(parts(0), parts(1)))
    } else if (parts.length == 1) {
      // Environment variable without value (will inherit from host)
      Right(EnvVar(parts(0), ""))
    } else {
      Left(s"Invalid environment variable format: $envStr")
    }
  }
  
  private def parseIntSafe(str: String, errorMsg: String): Either[String, Int] = {
    try {
      Right(str.toInt)
    } catch {
      case _: NumberFormatException => Left(errorMsg)
    }
  }
}