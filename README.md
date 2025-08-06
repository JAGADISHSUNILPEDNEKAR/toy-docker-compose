# Toy Docker Compose in Scala

A simplified implementation of Docker Compose functionality using Scala. This educational project demonstrates YAML parsing, configuration validation, and Docker container orchestration through shell commands.

## Features

- **YAML Configuration Parsing**: Parse Docker Compose-like YAML files
- **Service Orchestration**: Launch multiple Docker containers with dependencies
- **Configuration Validation**: Validate service configurations before execution
- **Dry Run Mode**: Preview commands without executing them
- **Dependency Resolution**: Start services in the correct order based on `depends_on`
- **Comprehensive Logging**: Colored terminal output with detailed logging

## Supported Configuration Options

- `image`: Docker image to use (required)
- `ports`: Port mappings (host:container)
- `volumes`: Volume mounts
- `environment`: Environment variables
- `command`: Override default command
- `restart`: Restart policy (no, always, on-failure, unless-stopped)
- `depends_on`: Service dependencies
- `working_dir`: Working directory in container
- `user`: User to run as
- `hostname`: Container hostname
- `container_name`: Custom container name
- `labels`: Container labels

## Prerequisites

- **Scala 2.13.12+** or **Scala 3.3.1+**
- **SBT 1.9.7+**
- **Docker** installed and running
- **Java 11+**

## Installation

1. Clone the repository:
```bash
git clone https://github.com/yourusername/toy-docker-compose.git
cd toy-docker-compose
```

2. Build the project:
```bash
sbt compile
```

3. Run tests:
```bash
sbt test
```

4. Create an executable JAR:
```bash
sbt assembly
```

## Usage

### Basic Commands

#### Start Services
```bash
# Using SBT
sbt "run up -f toy-compose.yml"

# Using assembled JAR
java -jar target/scala-2.13/toy-docker-compose-assembly-0.1.0.jar up -f toy-compose.yml

# Or create an alias
alias toy-compose="java -jar /path/to/toy-docker-compose-assembly-0.1.0.jar"
toy-compose up
```

#### Stop Services
```bash
toy-compose down -f toy-compose.yml
```

#### Dry Run Mode
Preview commands without executing:
```bash
toy-compose up --dry-run
```

#### List Running Services
```bash
toy-compose ps
```

#### View Logs
```bash
toy-compose logs -s web
toy-compose logs -s api --follow
```

### Command Line Options

```
toy-compose 0.1.0
Usage: toy-compose [up|down|ps|logs] [options]

Commands:
  up                    Start services defined in the configuration file
    -f, --file <path>   Path to configuration file (default: toy-compose.yml)
    --dry-run           Print commands without executing them
    -v, --verbose       Enable verbose logging

  down                  Stop and remove services
    -f, --file <path>   Path to configuration file (default: toy-compose.yml)
    --dry-run           Print commands without executing them

  ps                    List running services

  logs                  View logs from services
    -s, --service       Service name to show logs for (required)
    -f, --follow        Follow log output

  help                  Show this help message
```

## Example Configuration

Create a `toy-compose.yml` file:

```yaml
version: "3"

services:
  web:
    image: nginx:alpine
    ports:
      - "8080:80"
    volumes:
      - ./html:/usr/share/nginx/html:ro
    environment:
      - NGINX_HOST=localhost
    restart: unless-stopped
    depends_on:
      - api

  api:
    image: node:18-alpine
    working_dir: /app
    volumes:
      - ./app:/app
    ports:
      - "3000:3000"
    environment:
      - NODE_ENV=production
      - PORT=3000
      - DATABASE_URL=postgres://user:pass@db:5432/mydb
    command: npm start
    depends_on:
      - db

  db:
    image: postgres:15-alpine
    volumes:
      - postgres-data:/var/lib/postgresql/data
    environment:
      - POSTGRES_USER=user
      - POSTGRES_PASSWORD=pass
      - POSTGRES_DB=mydb
    ports:
      - "5432:5432"
    restart: always
```

## Project Structure

```
src/
├── main/scala/
│   ├── Main.scala                 # Entry point
│   ├── config/
│   │   ├── ConfigModels.scala     # Configuration data models
│   │   ├── ConfigParser.scala     # YAML parsing logic
│   │   └── ConfigValidator.scala  # Configuration validation
│   ├── docker/
│   │   ├── DockerCommandBuilder.scala  # Build Docker commands
│   │   └── DockerExecutor.scala        # Execute Docker commands
│   ├── cli/
│   │   ├── CLIParser.scala        # Command-line argument parsing
│   │   └── CLIModels.scala        # CLI data models
│   └── utils/
│       └── Logger.scala           # Logging utilities
└── test/scala/                    # Unit tests
```

## Development

### Running in Development
```bash
# Enable debug logging
DEBUG=true sbt "run up"

# Or via system property
sbt -Ddebug=true "run up"
```

### Adding New Features

1. **New Configuration Options**: Add to `ServiceConfig` in `ConfigModels.scala`
2. **New Commands**: Add to `Command` enum in `CLIModels.scala`
3. **New Docker Options**: Modify `DockerCommandBuilder.scala`

### Testing

Run all tests:
```bash
sbt test
```

Run specific test suite:
```bash
sbt "testOnly com.toydocker.config.ConfigParserSpec"
```

Generate test coverage report:
```bash
sbt coverage test coverageReport
```

## Limitations

This is a **toy implementation** for educational purposes. It does not support:

- Full Docker Compose v3 specification
- Networks configuration
- Build contexts
- Docker Swarm mode
- Health checks
- Resource limits
- Secrets management
- External volumes
- Scale command
- Service updates/rolling deployments

## Dependencies

- **SnakeYAML** (2.2): YAML parsing
- **Scopt** (4.1.0): Command-line parsing
- **Logback** (1.4.11): Logging backend
- **ScalaTest** (3.2.17): Testing framework
- **ScalaMock** (5.2.0): Mocking for tests

## Troubleshooting

### Common Issues

1. **Docker not found**
   ```
   Error: Failed to execute command: docker: command not found
   ```
   Solution: Ensure Docker is installed and in your PATH

2. **Permission denied**
   ```
   Error: Got permission denied while trying to connect to the Docker daemon
   ```
   Solution: Add your user to the docker group or run with sudo

3. **Port already in use**
   ```
   Error: bind: address already in use
   ```
   Solution: Change the port mapping or stop the conflicting service

4. **YAML parsing errors**
   ```
   Error: Configuration validation failed
   ```
   Solution: Check YAML syntax and required fields

### Debug Mode

Enable detailed logging:
```bash
export DEBUG=true
toy-compose up
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Add tests for new functionality
4. Ensure all tests pass
5. Submit a pull request

## License

MIT License - See LICENSE file for details

## Acknowledgments

- Inspired by Docker Compose
- Built with Scala and SBT
- Uses SnakeYAML for parsing

## Future Enhancements

- [ ] Watch mode for configuration changes
- [ ] Support for `.env` files
- [ ] Network management
- [ ] Volume management commands
- [ ] Service scaling
- [ ] Health check support
- [ ] Interactive CLI mode
- [ ] Configuration file validation command
- [ ] Export to standard Docker Compose format
- [ ] Support for multiple configuration files

## Contact

For questions or issues, please open a GitHub issue or contact the maintainers.