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
	OPEN    := start ""
else
	GRADLEW := ./gradlew
	BASH    ?= bash
	OPEN    := $(if $(filter Darwin,$(shell uname -s)),open,xdg-open)
endif

.DEFAULT_GOAL := help
.PHONY: help build test coverage test-db test-db-reset run clean up dev down restart rebuild logs ps health lgtm grafana dashboards hooks

help:
	$(info Uso: make [alvo])
	$(info )
	$(info Aplicacao local)
	$(info - build      compila e roda os testes (gradle build))
	$(info - test       roda os testes)
	$(info - coverage   testes + verificacao de cobertura JaCoCo (padrao do time))
	$(info - test-db    sobe so o MySQL de teste (porta 3307), para rodar testes pela IDE)
	$(info - test-db-reset recria o MySQL de teste do zero (dados em memoria))
	$(info - run        sobe a aplicacao local (gradle bootRun))
	$(info - clean      limpa o build)
	$(info )
	$(info Docker (dev/docker-compose.yaml))
	$(info - up         build da imagem e sobe o container (debug na porta 5005))
	$(info - dev        igual ao up e ja acompanha so o log da app (Ctrl+C sai do log, container segue))
	$(info - down       derruba o container)
	$(info - restart    derruba e sobe de novo, sem rebuild)
	$(info - rebuild    rebuild da imagem do zero, sem cache, e sobe)
	$(info - logs       acompanha os logs do container)
	$(info - ps         status dos containers)
	$(info - health     consulta o health check do actuator)
	$(info )
	$(info Observabilidade (OpenTelemetry))
	$(info - lgtm       sobe so o LGTM (para rodar a app pela IDE exportando para ele))
	$(info - grafana    abre o Grafana em http://localhost:3000)
	$(info - dashboards recarrega os dashboards de dev/grafana/dashboards)
	$(info )
	$(info Outros)
	$(info - hooks      ativa os git hooks de .githooks)
	@cd .

# build, test e coverage rodam os testes de contexto, que usam o MySQL de teste.
build: test-db
	cd .. && $(GRADLEW) build

test: test-db
	cd .. && $(GRADLEW) test

coverage: test-db
	cd .. && $(BASH) .claude/skills/gen-tests/scripts/check-coverage.sh .

# --wait só retorna quando o healthcheck do MySQL passar (aceitando conexões).
test-db:
	$(COMPOSE) up -d --wait mysql-test

test-db-reset:
	$(COMPOSE) rm -s -f mysql-test
	$(COMPOSE) up -d --wait mysql-test

run:
	cd .. && $(GRADLEW) bootRun

clean:
	cd .. && $(GRADLEW) clean

up:
	$(COMPOSE) up -d --build

# Build + sobe tudo e acompanha só o log da aplicação. Ctrl+C sai da
# visualização do log; os containers continuam rodando.
dev: up
	$(COMPOSE) logs -f algafood-api

# --profile test inclui o mysql-test, que fica fora do down sem ele.
down:
	$(COMPOSE) --profile test down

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

lgtm:
	$(COMPOSE) up -d lgtm

grafana:
	$(OPEN) http://localhost:3000

dashboards:
	curl -s -u admin:admin -X POST http://localhost:3000/api/admin/provisioning/dashboards/reload

hooks:
	cd .. && $(BASH) .githooks/install.sh
