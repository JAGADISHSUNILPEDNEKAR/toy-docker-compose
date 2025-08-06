package com.toydocker.config

import com.toydocker.utils.Logger

class ConfigValidator {
  private val logger = new Logger("ConfigValidator")
  
  def validate(config: ComposeConfig): Either[List[String], ComposeConfig] = {
    logger.debug("Validating configuration...")
    
    val errors = collection.mutable.ListBuffer[String]()
    
    // Validate that services exist
    if (config.services.isEmpty) {
      errors += "Configuration must contain at least one service"
    }
    
    // Validate each service
    config.services.foreach { case (name, service) =>
      validateService(name, service, config) match {
        case Left(serviceErrors) => errors ++= serviceErrors
        case Right(_) => // Valid
      }
    }
    
    if (errors.isEmpty) {
      logger.debug("Configuration is valid")
      Right(config)
    } else {
      logger.error(s"Configuration validation failed with ${errors.size} error(s)")
      Left(errors.toList)
    }
  }
  
  private def validateService(name: String, service: ServiceConfig, config: ComposeConfig): Either[List[String], ServiceConfig] = {
    val errors = collection.mutable.ListBuffer[String]()
    
    // Validate image
    if (service.image.trim.isEmpty) {
      errors += s"Service '$name': image cannot be empty"
    }
    
    // Validate ports
    service.ports.foreach { ports =>
      ports.foreach { portStr =>
        ConfigParsers.parsePort(portStr) match {
          case Left(error) => errors += s"Service '$name': $error"
          case Right(port) =>
            if (port.hostPort < 1 || port.hostPort > 65535) {
              errors += s"Service '$name': Invalid host port ${port.hostPort}"
            }
            if (port.containerPort < 1 || port.containerPort > 65535) {
              errors += s"Service '$name': Invalid container port ${port.containerPort}"
            }
        }
      }
    }
    
    // Validate volumes
    service.volumes.foreach { volumes =>
      volumes.foreach { volumeStr =>
        ConfigParsers.parseVolume(volumeStr) match {
          case Left(error) => errors += s"Service '$name': $error"
          case Right(volume) =>
            // Check for absolute paths where needed
            if (volume.hostPath.contains("/") && !volume.hostPath.startsWith("/") && 
                !volume.hostPath.startsWith("./") && !volume.hostPath.startsWith("~/")) {
              logger.warn(s"Service '$name': Volume host path '${volume.hostPath}' may need to be absolute")
            }
        }
      }
    }
    
    // Validate environment variables
    service.environment.foreach { envs =>
      envs.foreach { envStr =>
        ConfigParsers.parseEnv(envStr) match {
          case Left(error) => errors += s"Service '$name': $error"
          case Right(env) =>
            if (env.name.isEmpty) {
              errors += s"Service '$name': Environment variable name cannot be empty"
            }
        }
      }
    }
    
    // Validate restart policy
    service.restart.foreach { policy =>
      val validPolicies = Set("no", "always", "on-failure", "unless-stopped")
      if (!validPolicies.contains(policy)) {
        errors += s"Service '$name': Invalid restart policy '$policy'. Must be one of: ${validPolicies.mkString(", ")}"
      }
    }
    
    // Validate depends_on references
    service.dependsOn.foreach { deps =>
      deps.foreach { dep =>
        if (!config.services.contains(dep)) {
          errors += s"Service '$name': depends_on references unknown service '$dep'"
        }
        if (dep == name) {
          errors += s"Service '$name': cannot depend on itself"
        }
      }
    }
    
    // Validate container name
    service.containerName.foreach { containerName =>
      if (!containerName.matches("^[a-zA-Z0-9][a-zA-Z0-9_.-]*$")) {
        errors += s"Service '$name': Invalid container name '$containerName'. Must match [a-zA-Z0-9][a-zA-Z0-9_.-]*"
      }
    }
    
    if (errors.isEmpty) {
      Right(service)
    } else {
      Left(errors.toList)
    }
  }
  
  def checkCircularDependencies(config: ComposeConfig): Option[List[String]] = {
    def hasCycle(service: String, visited: Set[String], path: List[String]): Option[List[String]] = {
      if (path.contains(service)) {
        return Some(path.dropWhile(_ != service) :+ service)
      }
      if (visited.contains(service)) {
        return None
      }
      
      config.services.get(service).flatMap(_.dependsOn).getOrElse(Nil).foreach { dep =>
        hasCycle(dep, visited + service, path :+ service) match {
          case Some(cycle) => return Some(cycle)
          case None => // Continue
        }
      }
      None
    }
    
    config.services.keys.foreach { service =>
      hasCycle(service, Set.empty, List.empty) match {
        case Some(cycle) => return Some(cycle)
        case None => // Continue
      }
    }
    None
  }
}