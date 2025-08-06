package com.toydocker.cli

sealed trait Command
object Command {
  case object Up extends Command
  case object Down extends Command
  case object Ps extends Command
  case object Logs extends Command
  case object Help extends Command
}

case class CLIConfig(
  command: Command = Command.Help,
  configFile: String = "toy-compose.yml",
  dryRun: Boolean = false,
  verbose: Boolean = false,
  targetService: Option[String] = None,
  follow: Boolean = false
)