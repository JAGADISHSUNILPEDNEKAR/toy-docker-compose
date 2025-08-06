package com.toydocker

import cli.{CLIParser, CLIConfig, Command}
import config.{ConfigParser, ConfigValidator}
import docker.{DockerCommandBuilder, DockerExecutor}
import utils.Logger
import scala.util.{Try, Success, Failure}
import java.io.File

object Main extends App {
  val logger = new Logger("Main")
  
  CLIParser.parse(args, CLIConfig()) match {
    case Some(cliConfig) =>
      executeCommand(cliConfig)
    case None =>
      // CLI parser already printed help/error
      System.exit(1)
  }
  
  def executeCommand(config: CLIConfig): Unit = {
    config.command match {
      case Command.Up =>
        runUp(config)
      case Command.Down =>
        runDown(config)
      case Command.Help =>
        CLIParser.showHelp()
    }
  }
  
  def runUp(config: CLIConfig): Unit = {
    logger.info(s"Starting services from ${config.configFile}")
    
    val result = for {
      // Parse YAML configuration
      yamlConfig <- Try {
        val parser = new ConfigParser()
        val file = new File(config.configFile)
        if (!file.exists()) {
          throw new IllegalArgumentException(s"Configuration file not found: ${config.configFile}")
        }
        parser.parse(file)
      }
      
      // Validate configuration
      validatedConfig <- {
        val validator = new ConfigValidator()
        validator.validate(yamlConfig) match {
          case Left(errors) =>
            Failure(new IllegalArgumentException(s"Configuration validation failed:\n${errors.mkString("\n")}"))
          case Right(valid) =>
            Success(valid)
        }
      }
      
      // Build Docker commands
      dockerCommands <- Try {
        val builder = new DockerCommandBuilder()
        validatedConfig.services.map { case (name, service) =>
          name -> builder.buildRunCommand(name, service)
        }
      }
      
      // Execute commands
      results <- Try {
        val executor = new DockerExecutor(config.dryRun)
        
        if (config.dryRun) {
          logger.info("DRY RUN MODE - Commands that would be executed:")
          dockerCommands.foreach { case (name, cmd) =>
            logger.info(s"Service '$name': $cmd")
          }
          Map.empty[String, Either[String, String]]
        } else {
          dockerCommands.map { case (name, cmd) =>
            logger.info(s"Launching service '$name'...")
            logger.debug(s"Command: $cmd")
            name -> executor.execute(cmd)
          }
        }
      }
    } yield results
    
    result match {
      case Success(results) =>
        if (!config.dryRun) {
          results.foreach {
            case (name, Right(output)) =>
              logger.info(s"✓ Service '$name' started successfully")
              if (output.nonEmpty) logger.debug(s"Output: $output")
            case (name, Left(error)) =>
              logger.error(s"✗ Service '$name' failed to start: $error")
          }
          
          val failures = results.count(_._2.isLeft)
          if (failures > 0) {
            logger.error(s"$failures service(s) failed to start")
            System.exit(1)
          } else {
            logger.info(s"All ${results.size} service(s) started successfully")
          }
        }
        
      case Failure(exception) =>
        logger.error(s"Failed to start services: ${exception.getMessage}")
        exception.printStackTrace()
        System.exit(1)
    }
  }
  
  def runDown(config: CLIConfig): Unit = {
    logger.info(s"Stopping services from ${config.configFile}")
    
    val result = for {
      yamlConfig <- Try {
        val parser = new ConfigParser()
        parser.parse(new File(config.configFile))
      }
      
      stopCommands <- Try {
        val builder = new DockerCommandBuilder()
        yamlConfig.services.map { case (name, _) =>
          name -> builder.buildStopCommand(name)
        }
      }
      
      results <- Try {
        val executor = new DockerExecutor(config.dryRun)
        
        if (config.dryRun) {
          logger.info("DRY RUN MODE - Commands that would be executed:")
          stopCommands.foreach { case (name, cmd) =>
            logger.info(s"Service '$name': $cmd")
          }
          Map.empty[String, Either[String, String]]
        } else {
          stopCommands.map { case (name, cmd) =>
            logger.info(s"Stopping service '$name'...")
            name -> executor.execute(cmd)
          }
        }
      }
    } yield results
    
    result match {
      case Success(results) =>
        if (!config.dryRun) {
          results.foreach {
            case (name, Right(_)) =>
              logger.info(s"✓ Service '$name' stopped")
            case (name, Left(error)) =>
              logger.warn(s"Service '$name' may not have been running: $error")
          }
        }
      case Failure(exception) =>
        logger.error(s"Failed to stop services: ${exception.getMessage}")
    }
  }
}