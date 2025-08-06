package com.toydocker.docker

import scala.sys.process._
import com.toydocker.utils.Logger
import scala.util.{Try, Success, Failure}
import java.io.{ByteArrayOutputStream, PrintWriter}

class DockerExecutor(dryRun: Boolean = false) {
  private val logger = new Logger("DockerExecutor")
  
  def execute(command: String): Either[String, String] = {
    if (dryRun) {
      logger.info(s"[DRY RUN] Would execute: $command")
      Right("[DRY RUN]")
    } else {
      executeCommand(command)
    }
  }
  
  private def executeCommand(command: String): Either[String, String] = {
    val stdout = new ByteArrayOutputStream()
    val stderr = new ByteArrayOutputStream()
    val stdoutWriter = new PrintWriter(stdout)
    val stderrWriter = new PrintWriter(stderr)
    
    try {
      val exitCode = command ! ProcessLogger(
        stdoutWriter.println,
        stderrWriter.println
      )
      
      stdoutWriter.flush()
      stderrWriter.flush()
      
      val output = stdout.toString("UTF-8").trim
      val error = stderr.toString("UTF-8").trim
      
      if (exitCode == 0) {
        if (output.nonEmpty) {
          logger.debug(s"Command output: $output")
        }
        Right(output)
      } else {
        val errorMsg = if (error.nonEmpty) error else s"Command failed with exit code $exitCode"
        logger.error(s"Command failed: $errorMsg")
        Left(errorMsg)
      }
    } catch {
      case e: Exception =>
        logger.error(s"Exception executing command: ${e.getMessage}")
        Left(s"Failed to execute command: ${e.getMessage}")
    } finally {
      stdoutWriter.close()
      stderrWriter.close()
    }
  }
  
  def checkDockerAvailable(): Either[String, String] = {
    executeCommand("docker --version")
  }
  
  def isContainerRunning(containerName: String): Boolean = {
    val command = s"docker ps --format '{{.Names}}' | grep -q '^$containerName$$'"
    executeCommand(command).isRight
  }
  
  def getContainerStatus(containerName: String): Option[String] = {
    val command = s"docker inspect --format='{{.State.Status}}' $containerName"
    executeCommand(command) match {
      case Right(status) => Some(status.trim)
      case Left(_) => None
    }
  }
  
  def executeInOrder(commands: List[(String, String)], stopOnError: Boolean = true): Map[String, Either[String, String]] = {
    val results = collection.mutable.LinkedHashMap[String, Either[String, String]]()
    
    for ((name, command) <- commands) {
      val result = execute(command)
      results(name) = result
      
      if (stopOnError && result.isLeft) {
        logger.error(s"Stopping execution due to error in service '$name'")
        return results.toMap
      }
    }
    
    results.toMap
  }
  
  def executeWithDependencies(
    services: Map[String, (String, Option[List[String]])] // name -> (command, dependencies)
  ): Map[String, Either[String, String]] = {
    val results = collection.mutable.LinkedHashMap[String, Either[String, String]]()
    val completed = collection.mutable.Set[String]()
    
    def canExecute(deps: Option[List[String]]): Boolean = {
      deps.forall(_.forall(completed.contains))
    }
    
    def allDependenciesSuccessful(deps: Option[List[String]]): Boolean = {
      deps.forall(_.forall(dep => results.get(dep).exists(_.isRight)))
    }
    
    var remaining = services.toList
    var lastSize = remaining.size + 1
    
    while (remaining.nonEmpty && remaining.size < lastSize) {
      lastSize = remaining.size
      val (ready, notReady) = remaining.partition { case (_, (_, deps)) => canExecute(deps) }
      
      for ((name, (command, deps)) <- ready) {
        if (allDependenciesSuccessful(deps)) {
          logger.info(s"Executing service '$name' (dependencies satisfied)")
          results(name) = execute(command)
        } else {
          val failedDeps = deps.getOrElse(Nil).filter(dep => results.get(dep).exists(_.isLeft))
          logger.warn(s"Skipping service '$name' due to failed dependencies: ${failedDeps.mkString(", ")}")
          results(name) = Left(s"Dependencies failed: ${failedDeps.mkString(", ")}")
        }
        completed += name
      }
      
      remaining = notReady
    }
    
    // Handle any remaining services (likely circular dependencies)
    for ((name, _) <- remaining) {
      logger.error(s"Could not execute service '$name' - possible circular dependency")
      results(name) = Left("Could not resolve dependencies")
    }
    
    results.toMap
  }
}