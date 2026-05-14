# RXBuddy V2 Makefile
# Convenient commands for development

.PHONY: help build up down logs restart clean db-shell app-shell test

# Default target
help:
	@echo "RXBuddy V2 Development Commands"
	@echo "================================"
	@echo "make build          - Build Docker images"
	@echo "make up             - Start core services (postgres, redis, kafka, minio)"
	@echo "make up-dev         - Start all + pgAdmin"
	@echo "make up-monitoring  - Start all + Prometheus & Grafana"
	@echo "make up-all         - Start everything"
	@echo "make down           - Stop all services"
	@echo "make logs           - View all logs"
	@echo "make logs-app       - View app logs only"
	@echo "make logs-db        - View database logs only"
	@echo "make logs-kafka     - View Kafka logs"
	@echo "make restart        - Restart all services"
	@echo "make clean          - Stop services and remove volumes"
	@echo "make db-shell       - Open PostgreSQL shell"
	@echo "make redis-shell    - Open Redis CLI"
	@echo "make app-shell      - Open app container shell"
	@echo "make test           - Run tests"
	@echo "make mvn-clean      - Maven clean"
	@echo "make mvn-package    - Maven package (skip tests)"

# Build Docker images
build:
	docker-compose build

# Start services
up:
	docker-compose up -d

# Start services with dev profile (includes pgAdmin)
up-dev:
	docker-compose --profile dev up -d

# Start with monitoring (Prometheus + Grafana)
up-monitoring:
	docker-compose --profile monitoring up -d

# Start everything
up-all:
	docker-compose --profile dev --profile monitoring up -d

# Stop services
down:
	docker-compose down

# View logs
logs:
	docker-compose logs -f

logs-app:
	docker-compose logs -f app

logs-db:
	docker-compose logs -f postgres

logs-kafka:
	docker-compose logs -f kafka

logs-redis:
	docker-compose logs -f redis

# Restart services
restart:
	docker-compose restart

# Clean up (remove volumes)
clean:
	docker-compose down -v
	docker system prune -f

# Open PostgreSQL shell
db-shell:
	docker-compose exec postgres psql -U rxbuddy -d rxbuddy

# Open Redis CLI
redis-shell:
	docker-compose exec redis redis-cli

# Open app container shell
app-shell:
	docker-compose exec app sh

# Run tests
test:
	mvn test

# Maven clean
mvn-clean:
	mvn clean

# Maven package
mvn-package:
	mvn clean package -DskipTests
