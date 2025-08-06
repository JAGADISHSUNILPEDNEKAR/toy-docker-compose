package com.toydocker.config

import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers

class ConfigParserSpec extends AnyFlatSpec with Matchers {
  
  "ConfigParser" should "parse a simple service configuration" in {
    val yaml = """
      |version: "3"
      |services:
      |  web:
      |    image: nginx:alpine
      |    ports:
      |      - "8080:80"
      |""".stripMargin
    
    val parser = new ConfigParser()
    val config = parser.parseString(yaml)
    
    config.version shouldBe Some("3")
    config.services should have size 1
    config.services.get("web") shouldBe defined
    
    val webService = config.services("web")
    webService.image shouldBe "nginx:alpine"
    webService.ports shouldBe Some(List("8080:80"))
  }
  
  "ConfigParser" should "parse environment variables as list" in {
    val yaml = """
      |services:
      |  app:
      |    image: myapp:latest
      |    environment:
      |      - FOO=bar
      |      - BAZ=qux
      |""".stripMargin
    
    val parser = new ConfigParser()
    val config = parser.parseString(yaml)
    
    val appService = config.services("app")
    appService.environment shouldBe Some(List("FOO=bar", "BAZ=qux"))
  }
  
  "ConfigParser" should "parse environment variables as map" in {
    val yaml = """
      |services:
      |  app:
      |    image: myapp:latest
      |    environment:
      |      FOO: bar
      |      BAZ: qux
      |""".stripMargin
    
    val parser = new ConfigParser()
    val config = parser.parseString(yaml)
    
    val appService = config.services("app")
    appService.environment.get should contain allOf("FOO=bar", "BAZ=qux")
  }
  
  "ConfigParser" should "parse volumes configuration" in {
    val yaml = """
      |services:
      |  db:
      |    image: postgres:alpine
      |    volumes:
      |      - /data/postgres:/var/lib/postgresql/data
      |      - dbdata:/backup:ro
      |""".stripMargin
    
    val parser = new ConfigParser()
    val config = parser.parseString(yaml)
    
    val dbService = config.services("db")
    dbService.volumes shouldBe Some(List(
      "/data/postgres:/var/lib/postgresql/data",
      "dbdata:/backup:ro"
    ))
  }
  
  "ConfigParser" should "parse depends_on configuration" in {
    val yaml = """
      |services:
      |  web:
      |    image: nginx:alpine
      |    depends_on:
      |      - db
      |      - cache
      |  db:
      |    image: postgres:alpine
      |  cache:
      |    image: redis:alpine
      |""".stripMargin
    
    val parser = new ConfigParser()
    val config = parser.parseString(yaml)
    
    config.services should have size 3
    val webService = config.services("web")
    webService.dependsOn shouldBe Some(List("db", "cache"))
  }
  
  "ConfigParser" should "parse labels as map" in {
    val yaml = """
      |services:
      |  web:
      |    image: nginx:alpine
      |    labels:
      |      com.example.description: "Web Server"
      |      com.example.version: "1.0"
      |""".stripMargin
    
    val parser = new ConfigParser()
    val config = parser.parseString(yaml)
    
    val webService = config.services("web")
    webService.labels shouldBe Some(Map(
      "com.example.description" -> "Web Server",
      "com.example.version" -> "1.0"
    ))
  }
  
  "ConfigParser" should "parse all optional fields" in {
    val yaml = """
      |services:
      |  app:
      |    image: myapp:latest
      |    container_name: my-app-container
      |    hostname: myapp
      |    user: "1000:1000"
      |    working_dir: /app
      |    restart: always
      |    command: npm start
      |""".stripMargin
    
    val parser = new ConfigParser()
    val config = parser.parseString(yaml)
    
    val appService = config.services("app")
    appService.containerName shouldBe Some("my-app-container")
    appService.hostname shouldBe Some("myapp")
    appService.user shouldBe Some("1000:1000")
    appService.workingDir shouldBe Some("/app")
    appService.restart shouldBe Some("always")
    appService.command shouldBe Some("npm start")
  }
  
  "ConfigParser" should "throw exception for missing image" in {
    val yaml = """
      |services:
      |  web:
      |    ports:
      |      - "8080:80"
      |""".stripMargin
    
    val parser = new ConfigParser()
    an[IllegalArgumentException] should be thrownBy parser.parseString(yaml)
  }
  
  "ConfigParser" should "throw exception for missing services section" in {
    val yaml = """
      |version: "3"
      |""".stripMargin
    
    val parser = new ConfigParser()
    an[IllegalArgumentException] should be thrownBy parser.parseString(yaml)
  }
}