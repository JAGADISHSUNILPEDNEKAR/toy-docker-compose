package com.toydocker.utils

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class Logger(name: String) {
  private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
  
  // ANSI color codes for terminal output
  private val RESET = "\u001B[0m"
  private val RED = "\u001B[31m"
  private val GREEN = "\u001B[32m"
  private val YELLOW = "\u001B[33m"
  private val BLUE = "\u001B[34m"
  private val PURPLE = "\u001B[35m"
  private val CYAN = "\u001B[36m"
  private val GRAY = "\u001B[90m"
  
  private def timestamp: String = LocalDateTime.now().format(timeFormatter)
  
  def debug(message: String): Unit = {
    if (System.getenv("DEBUG") != null || System.getProperty("debug") != null) {
      println(s"$GRAY[$timestamp] [DEBUG] [$name] $message$RESET")
    }
  }
  
  def info(message: String): Unit = {
    println(s"$BLUE[$timestamp] [INFO] [$name]$RESET $message")
  }
  
  def warn(message: String): Unit = {
    println(s"$YELLOW[$timestamp] [WARN] [$name] $message$RESET")
  }
  
  def error(message: String): Unit = {
    System.err.println(s"$RED[$timestamp] [ERROR] [$name] $message$RESET")
  }
  
  def success(message: String): Unit = {
    println(s"$GREEN[$timestamp] [SUCCESS] [$name] $message$RESET")
  }
}

object Logger {
  def apply(name: String): Logger = new Logger(name)
}