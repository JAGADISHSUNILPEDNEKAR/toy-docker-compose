package com.toydocker.config

import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.Constructor
import java.io.{File, FileInputStream}
import scala.jdk.CollectionConverters._
import scala.util.{Try, Using}
import com.toydocker.utils.Logger

class ConfigParser {
  private val logger = new Logger("ConfigParser")
  private val yaml = new Yaml()
  
  def parse(file: File): ComposeConfig = {
    logger.debug(s"Parsing configuration file: ${file.getAbsolutePath}")
    
    Using(new FileInputStream(file)) { inputStream =>
      val rawConfig = yaml.load[java.util.Map[String, Any]](inputStream)
      parseComposeConfig(rawConfig.asScala.toMap)
    }.fold(
      error => throw new RuntimeException(s"Failed to parse YAML file: ${error.getMessage}", error),
      identity
    )
  }
  
  def parseString(yamlContent: String): ComposeConfig = {
    val rawConfig = yaml.load[java.util.Map[String, Any]](yamlContent)
    parseComposeConfig(rawConfig.asScala.toMap)
  }
  
  private def parseComposeConfig(raw: Map[String, Any]): ComposeConfig = {
    val version = raw.get("version").map(_.toString)
    val services = raw.get("services") match {
      case Some(servicesMap: java.util.Map[_, _]) =>
        parseServices(servicesMap.asScala.toMap.asInstanceOf[Map[String, Any]])
      case Some(other) =>
        throw new IllegalArgumentException(s"'services' must be a map, got: ${other.getClass}")
      case None =>
        throw new IllegalArgumentException("Configuration must contain 'services' section")
    }
    
    ComposeConfig(version, services)
  }
  
  private def parseServices(raw: Map[String, Any]): Map[String, ServiceConfig] = {
    raw.map { case (name, serviceData) =>
      serviceData match {
        case serviceMap: java.util.Map[_, _] =>
          name -> parseService(serviceMap.asScala.toMap.asInstanceOf[Map[String, Any]])
        case _ =>
          throw new IllegalArgumentException(s"Service '$name' configuration must be a map")
      }
    }
  }
  
  private def parseService(raw: Map[String, Any]): ServiceConfig = {
    val image = raw.get("image") match {
      case Some(img: String) => img
      case Some(other) => throw new IllegalArgumentException(s"'image' must be a string, got: $other")
      case None => throw new IllegalArgumentException("Service must have an 'image' field")
    }
    
    ServiceConfig(
      image = image,
      ports = parseStringList(raw.get("ports")),
      volumes = parseStringList(raw.get("volumes")),
      environment = parseEnvironment(raw.get("environment")),
      command = raw.get("command").map(_.toString),
      restart = raw.get("restart").map(_.toString),
      dependsOn = parseStringList(raw.get("depends_on")),
      workingDir = raw.get("working_dir").map(_.toString),
      user = raw.get("user").map(_.toString),
      hostname = raw.get("hostname").map(_.toString),
      containerName = raw.get("container_name").map(_.toString),
      labels = parseLabels(raw.get("labels"))
    )
  }
  
  private def parseStringList(value: Option[Any]): Option[List[String]] = {
    value match {
      case Some(list: java.util.List[_]) =>
        Some(list.asScala.toList.map(_.toString))
      case Some(single: String) =>
        Some(List(single))
      case None =>
        None
      case Some(other) =>
        logger.warn(s"Expected list or string, got: ${other.getClass}")
        None
    }
  }
  
  private def parseEnvironment(value: Option[Any]): Option[List[String]] = {
    value match {
      case Some(list: java.util.List[_]) =>
        Some(list.asScala.toList.map(_.toString))
      case Some(map: java.util.Map[_, _]) =>
        Some(map.asScala.toList.map { case (k, v) => s"$k=$v" })
      case None =>
        None
      case Some(other) =>
        logger.warn(s"Expected list or map for environment, got: ${other.getClass}")
        None
    }
  }
  
  private def parseLabels(value: Option[Any]): Option[Map[String, String]] = {
    value match {
      case Some(map: java.util.Map[_, _]) =>
        Some(map.asScala.toMap.map { case (k, v) => k.toString -> v.toString })
      case Some(list: java.util.List[_]) =>
        // Parse list of "key=value" strings
        val labelMap = list.asScala.toList.flatMap { item =>
          val str = item.toString
          val parts = str.split("=", 2)
          if (parts.length == 2) Some(parts(0) -> parts(1))
          else {
            logger.warn(s"Invalid label format: $str")
            None
          }
        }.toMap
        if (labelMap.nonEmpty) Some(labelMap) else None
      case None =>
        None
      case Some(other) =>
        logger.warn(s"Expected map or list for labels, got: ${other.getClass}")
        None
    }
  }
}