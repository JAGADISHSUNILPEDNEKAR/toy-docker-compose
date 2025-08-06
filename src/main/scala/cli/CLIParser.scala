package com.toydocker.cli

import scopt.OParser

object CLIParser {
  private val builder = OParser.builder[CLIConfig]
  import builder._
  
  private val parser = OParser.sequence(
    programName("toy-compose"),
    head("toy-compose", "0.1.0"),
    help("help").text("prints this usage text"),
    
    cmd("up")
      .action((_, c) => c.copy(command = Command.Up))
      .text("Start services defined in the configuration file")
      .children(
        opt[String]('f', "file")
          .action((x, c) => c.copy(configFile = x))
          .text("Path to configuration file (default: toy-compose.yml)"),
        opt[Unit]("dry-run")
          .action((_, c) => c.copy(dryRun = true))
          .text("Print commands without executing them"),
        opt[Unit]('v', "verbose")
          .action((_, c) => c.copy(verbose = true))
          .text("Enable verbose logging")
      ),
    
    cmd("down")
      .action((_, c) => c.copy(command = Command.Down))
      .text("Stop and remove services")
      .children(
        opt[String]('f', "file")
          .action((x, c) => c.copy(configFile = x))
          .text("Path to configuration file (default: toy-compose.yml)"),
        opt[Unit]("dry-run")
          .action((_, c) => c.copy(dryRun = true))
          .text("Print commands without executing them")
      ),
    
    cmd("ps")
      .action((_, c) => c.copy(command = Command.Ps))
      .text("List running services"),
    
    cmd("logs")
      .action((_, c) => c.copy(command = Command.Logs))
      .text("View logs from services")
      .children(
        opt[String]('s', "service")
          .action((x, c) => c.copy(targetService = Some(x)))
          .text("Service name to show logs for"),
        opt[Unit]('f', "follow")
          .action((_, c) => c.copy(follow = true))
          .text("Follow log output")
      ),
    
    checkConfig { c =>
      c.command match {
        case Command.Logs if c.targetService.isEmpty =>
          failure("logs command requires --service option")
        case _ =>
          success
      }
    }
  )
  
  def parse(args: Array[String], default: CLIConfig): Option[CLIConfig] = {
    OParser.parse(parser, args, default)
  }
  
  def showHelp(): Unit = {
    OParser.usage(parser)
  }
}