package com.toydocker.config

import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers

class ConfigValidatorSpec extends AnyFlatSpec with Matchers {
  
  "ConfigValidator" should "validate a valid configuration" in {
    val config = ComposeConfig(
      version = Some("3"),
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          ports = Some(List("8080:80"))
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) shouldBe Right(config)
  }
  
  "ConfigValidator" should "reject empty services" in {
    val config = ComposeConfig(
      version = Some("3"),
      services = Map.empty
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors should contain("Configuration must contain at least one service")
      case Right(_) =>
        fail("Should have rejected empty services")
    }
  }
  
  "ConfigValidator" should "reject empty image" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(image = "")
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors.exists(_.contains("image cannot be empty")) shouldBe true
      case Right(_) =>
        fail("Should have rejected empty image")
    }
  }
  
  "ConfigValidator" should "validate port ranges" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          ports = Some(List("70000:80"))  // Invalid host port
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors.exists(_.contains("Invalid host port 70000")) shouldBe true
      case Right(_) =>
        fail("Should have rejected invalid port")
    }
  }
  
  "ConfigValidator" should "validate port format" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          ports = Some(List("invalid:port:format:here"))
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors.exists(_.contains("Invalid port mapping format")) shouldBe true
      case Right(_) =>
        fail("Should have rejected invalid port format")
    }
  }
  
  "ConfigValidator" should "validate restart policy" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          restart = Some("invalid-policy")
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors.exists(_.contains("Invalid restart policy")) shouldBe true
      case Right(_) =>
        fail("Should have rejected invalid restart policy")
    }
  }
  
  "ConfigValidator" should "validate depends_on references" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          dependsOn = Some(List("db", "nonexistent"))
        ),
        "db" -> ServiceConfig(
          image = "postgres:alpine"
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors.exists(_.contains("depends_on references unknown service 'nonexistent'")) shouldBe true
      case Right(_) =>
        fail("Should have rejected unknown dependency")
    }
  }
  
  "ConfigValidator" should "reject self-dependency" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          dependsOn = Some(List("web"))
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors.exists(_.contains("cannot depend on itself")) shouldBe true
      case Right(_) =>
        fail("Should have rejected self-dependency")
    }
  }
  
  "ConfigValidator" should "validate container name format" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          containerName = Some("invalid name with spaces")
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.validate(config) match {
      case Left(errors) =>
        errors.exists(_.contains("Invalid container name")) shouldBe true
      case Right(_) =>
        fail("Should have rejected invalid container name")
    }
  }
  
  "ConfigValidator" should "detect circular dependencies" in {
    val config = ComposeConfig(
      services = Map(
        "web" -> ServiceConfig(
          image = "nginx:alpine",
          dependsOn = Some(List("db"))
        ),
        "db" -> ServiceConfig(
          image = "postgres:alpine",
          dependsOn = Some(List("cache"))
        ),
        "cache" -> ServiceConfig(
          image = "redis:alpine",
          dependsOn = Some(List("web"))
        )
      )
    )
    
    val validator = new ConfigValidator()
    validator.checkCircularDependencies(config) match {
      case Some(cycle) =>
        cycle should contain allOf("web", "db", "cache")
      case None =>
        fail("Should have detected circular dependency")
    }
  }
}