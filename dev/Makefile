# Atalhos de desenvolvimento da algafood-api.
# Rode de dentro de dev/ (`make up`) ou da raiz do projeto (`make -C dev up`).

HEALTH_URL := http://localhost:8080/algafood-api/actuator/health
COMPOSE    := docker compose -f docker-compose.yaml

ifeq ($(OS),Windows_NT)
	# Fixa o cmd.exe para o comportamento ser o mesmo chamando do PowerShell ou
	# do Git Bash. No cmd, "bash" resolve para o WSL, então os scripts .sh usam
	# o bash do Git for Windows (sobrescreva com: make coverage BASH="...").
	SHELL   := cmd.exe
	GRADLEW := .\gradlew.bat
	BASH    ?= "C:/Program Files/Git/bin/bash.exe"
else
	GRADLEW := ./gradlew
	BASH    ?= bash
endif

.DEFAULT_GOAL := help
.PHONY: help build test coverage run clean up down restart rebuild logs ps health hooks

help:
	$(info Uso: make [alvo])
	$(info )
	$(info Aplicacao local)
	$(info - build      compila e roda os testes (gradle build))
	$(info - test       roda os testes)
	$(info - coverage   testes + verificacao de cobertura JaCoCo (padrao do time))
	$(info - run        sobe a aplicacao local (gradle bootRun))
	$(info - clean      limpa o build)
	$(info )
	$(info Docker (dev/docker-compose.yaml))
	$(info - up         build da imagem e sobe o container (debug na porta 5005))
	$(info - down       derruba o container)
	$(info - restart    derruba e sobe de novo, sem rebuild)
	$(info - rebuild    rebuild da imagem do zero, sem cache, e sobe)
	$(info - logs       acompanha os logs do container)
	$(info - ps         status dos containers)
	$(info - health     consulta o health check do actuator)
	$(info )
	$(info Outros)
	$(info - hooks      ativa os git hooks de .githooks)
	@cd .

build:
	cd .. && $(GRADLEW) build

test:
	cd .. && $(GRADLEW) test

coverage:
	cd .. && $(BASH) .claude/skills/gen-tests/scripts/check-coverage.sh .

run:
	cd .. && $(GRADLEW) bootRun

clean:
	cd .. && $(GRADLEW) clean

up:
	$(COMPOSE) up -d --build

down:
	$(COMPOSE) down

restart:
	$(COMPOSE) down
	$(COMPOSE) up -d

rebuild:
	$(COMPOSE) build --no-cache
	$(COMPOSE) up -d

logs:
	$(COMPOSE) logs -f

ps:
	$(COMPOSE) ps

health:
	curl -s $(HEALTH_URL)

hooks:
	cd .. && $(BASH) .githooks/install.sh
